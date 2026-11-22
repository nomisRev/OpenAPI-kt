package io.github.nomisrev.openapi

private val KotlinIdentifierRegex = Regex("^[A-Za-z_][A-Za-z0-9_]*$")

/**
 * Properties of one class that [toParamName] gives one Kotlin name, [kotlinName], and the name each has instead:
 * [allocated] is the JSON name and the Kotlin name of each, in the order of the document.
 */
internal data class PropertyNameCollision(val kotlinName: String, val allocated: List<Pair<String, String>>)

/**
 * The Kotlin names of the properties of one class ([propertyNames]). Every piece of generated code that names a
 * property of a class asks this, so that the constructor, the code that reads the property and the code that builds
 * the class cannot disagree.
 */
internal class PropertyNames(
    private val names: Map<String, String>,
    private val typeNames: Map<String, String>,
    val collisions: List<PropertyNameCollision>,
) {
    /** The name of the property [jsonName], as written in generated code: back-ticked when it is not an identifier. */
    operator fun get(jsonName: String): String = names[jsonName] ?: jsonName.toParamName()

    /**
     * The simple name of the type the property [jsonName] declares inline, when it is not the one its JSON name gives
     * it (`NamingContext.ObjectProperty`): `null` for every property but those of [typeNames].
     */
    fun typeName(jsonName: String): String? = typeNames[jsonName]

    /** The inline types that are not named after the JSON name of their property, by that JSON name. */
    val renamedTypes: Map<String, String> get() = typeNames

    companion object {
        val None = PropertyNames(emptyMap(), emptyMap(), emptyList())
    }
}

/** The Kotlin names of the properties of this object, see [propertyNames]. */
internal fun Model.Object.propertyNames(): PropertyNames = propertyNames(properties.keys)

/**
 * The Kotlin names of the properties [jsonNames] of one class, in the order of the document. A property is named
 * [toParamName] of its JSON name, as it always was, unless another property of the class has that name too
 * (`caller-name` and `caller_name`, `@id` and `id`): the document declares both, each with its own name on the wire, so
 * both are properties of the class. Those properties are named in this order:
 *
 * 1. A property whose JSON name is a Kotlin identifier has that name as written: `id`, `caller_name`, `_version`.
 * 2. The first of the others keeps the name they all have, when it is still free: `callerName` for `caller-name`.
 * 3. A property whose JSON name starts with `@` spells it `at`, when that name is free: `atId` for `@id`.
 * 4. What is left gets the first free number from 2, as [uniqueNames] does for path segments: `xAxis2` for `x-axis`
 *    next to `xAxis`.
 *
 * The types such properties declare inline would have one name too (`CallerType` for `caller-type` and `caller_type`):
 * those that do are named after the Kotlin name of their property instead (`CallerType` and `Caller_type`).
 */
internal fun propertyNames(jsonNames: Collection<String>): PropertyNames {
    val wanted = jsonNames.associateWith { it.toParamName() }
    val groups = wanted.entries.groupBy({ it.value }, { it.key }).filterValues { it.size > 1 }
    if (groups.isEmpty()) return PropertyNames.None

    val names = mutableMapOf<String, String>()
    val taken = wanted.values.filterNot { it in groups }.mapTo(mutableSetOf()) { it.unescapeBackticks() }
    fun take(jsonName: String, name: String): Boolean =
        taken.add(name).also { free -> if (free) names[jsonName] = name.escaped() }

    groups.values.flatten().filter { it.isKotlinIdentifier() }.forEach { take(it, it) }
    groups.forEach { [name, members] -> members.firstOrNull { it !in names }?.let { take(it, name.unescapeBackticks()) } }
    groups.values.flatten().filter { it !in names && it.startsWith("@") }.forEach { jsonName ->
        take(jsonName, "at ${jsonName.drop(1)}".toParamName().unescapeBackticks())
    }
    groups.forEach { [name, members] ->
        members.filter { it !in names }.forEach { jsonName ->
            val base = name.unescapeBackticks()
            take(jsonName, generateSequence(2) { it + 1 }.map { "$base$it" }.first { it !in taken })
        }
    }

    val typeNames = mutableMapOf<String, String>()
    groups.values.forEach { members ->
        val byTypeName = members.groupBy { sanitizeSimpleName(it.toPascalCase()) }
        val takenTypes = byTypeName.filterValues { it.size == 1 }.keys.toMutableSet()
        byTypeName.values.filter { it.size > 1 }.flatten().forEach { jsonName ->
            val preferred = sanitizeSimpleName(names.getValue(jsonName).unescapeBackticks().replaceFirstChar(Char::uppercase))
            typeNames[jsonName] = freeNestedName(preferred, takenTypes).also(takenTypes::add)
        }
    }
    return PropertyNames(
        names = names,
        typeNames = typeNames,
        collisions = groups.map { [name, members] ->
            PropertyNameCollision(name.unescapeBackticks(), members.map { it to names.getValue(it).unescapeBackticks() })
        },
    )
}

/** Whether this JSON name is a name a Kotlin property can have as written (a keyword is back-ticked). */
private fun String.isKotlinIdentifier(): Boolean = matches(KotlinIdentifierRegex) && any { it != '_' }

/**
 * The names of the inline types of the properties of the objects of these models that are not named after the JSON name
 * of their property ([PropertyNames.typeName]), by the context of the object: [RenderConfig.propertyTypeNames].
 */
internal fun List<Model.Object>.propertyTypeNames(): Map<NamingContext, Map<String, String>> =
    buildMap {
        this@propertyTypeNames.forEach { model ->
            val renamed = model.propertyNames().renamedTypes
            if (renamed.isNotEmpty()) put(model.context, renamed)
        }
    }

/**
 * A warning for each class with properties that have one Kotlin name ([propertyNames]): the class, the JSON names and
 * the Kotlin names they are generated as. Some of these pairs are a mistake of the document (a property that was
 * renamed and left behind), which the reader of the warning can tell and the generator cannot.
 */
internal fun List<Model.Object>.propertyNameCollisionDiagnostics(config: RenderConfig): List<GenerationDiagnostic> =
    mapNotNull { model ->
        val collisions = model.propertyNames().collisions.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val described = collisions.joinToString("; ") { collision ->
            "properties ${collision.allocated.map { it.first }.quotedList()} have the Kotlin name " +
                "'${collision.kotlinName}', so they are generated as ${collision.allocated.map { it.second }.quotedList()}"
        }
        "Class ${model.context.toClassName(config).simpleNames.joinToString(".")}: $described. " +
            "Each has its own name on the wire; check that the document means them to be different properties."
    }.distinct().map { GenerationDiagnostic(GenerationDiagnosticSeverity.Warning, it) }

/** `'a' and 'b'`, `'a', 'b' and 'c'`. */
private fun List<String>.quotedList(): String =
    dropLast(1).joinToString(", ") { "'$it'" } + " and '${last()}'"
