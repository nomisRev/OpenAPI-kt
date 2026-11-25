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
    val collisions: List<PropertyNameCollision>,
    /**
     * The properties whose JSON name has no letter or digit, each with the name it is generated as (`property0`), in
     * the order of the document.
     */
    val located: List<Pair<String, String>> = emptyList(),
) {
    /** The name of the property [jsonName], as written in generated code: back-ticked when it is not an identifier. */
    operator fun get(jsonName: String): String = names[jsonName] ?: jsonName.toParamName()

    companion object {
        val None = PropertyNames(emptyMap(), emptyList())
    }
}

/** The word a symbol a JSON name starts with is spelled as, when the name without the symbol is taken: `atId`. */
private val SymbolWords = mapOf('@' to "at", '$' to "dollar")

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
 * 3. A property whose JSON name starts with `@` or `$` spells it `at` or `dollar`, when that name is free: `atId` for
 *    `@id`, `dollarId` for `$id`.
 * 4. What is left gets the first free number from 2, as [uniqueNames] does for path segments: `xAxis2` for `x-axis`
 *    next to `xAxis`.
 *
 * Before any of this, a property whose JSON name has no letter or digit (`""`, `...`, `--`, `_`), which names nothing in
 * Kotlin, is `property0`, `property1`, counted over such properties of the class in the order of the document and
 * past a number that another property has by its own name, as a parameter of such a name is `query0` and a form
 * field `field0` ([operationArguments]). It keeps its name on the wire.
 *
 * The types the properties of a class declare inline are named by [nestedTypeNames].
 */
internal fun propertyNames(jsonNames: Collection<String>): PropertyNames {
    val [unnamed, named] = jsonNames.partition { it.none(Char::isLetterOrDigit) }
    val wanted = named.associateWith { it.toParamName() }
    val groups = wanted.entries.groupBy({ it.value }, { it.key }).filterValues { it.size > 1 }
    if (groups.isEmpty() && unnamed.isEmpty()) return PropertyNames.None

    val names = mutableMapOf<String, String>()
    val declared = wanted.values.mapTo(mutableSetOf()) { it.unescapeBackticks() }
    val free = generateSequence(0) { it + 1 }.map { "property$it" }.filter { it !in declared }.iterator()
    val located = unnamed.map { jsonName -> jsonName to free.next().also { names[jsonName] = it } }
    val taken = wanted.values.filterNot { it in groups }.mapTo(mutableSetOf()) { it.unescapeBackticks() }
    taken += located.map { it.second }
    fun take(jsonName: String, name: String): Boolean =
        taken.add(name).also { free -> if (free) names[jsonName] = name.escaped() }

    groups.values.flatten().filter { it.isKotlinIdentifier() }.forEach { take(it, it) }
    groups.forEach { [name, members] -> members.firstOrNull { it !in names }?.let { take(it, name.unescapeBackticks()) } }
    groups.values.flatten().filter { it !in names }.forEach { jsonName ->
        val word = jsonName.firstOrNull()?.let(SymbolWords::get) ?: return@forEach
        take(jsonName, "$word ${jsonName.drop(1)}".toParamName().unescapeBackticks())
    }
    groups.forEach { [name, members] ->
        members.filter { it !in names }.forEach { jsonName ->
            val base = name.unescapeBackticks()
            take(jsonName, generateSequence(2) { it + 1 }.map { "$base$it" }.first { it !in taken })
        }
    }

    return PropertyNames(
        names = names,
        collisions = groups.map { [name, members] ->
            PropertyNameCollision(name.unescapeBackticks(), members.map { it to names.getValue(it).unescapeBackticks() })
        },
        located = located,
    )
}

/** Whether this JSON name is a name a Kotlin property can have as written (a keyword is back-ticked). */
private fun String.isKotlinIdentifier(): Boolean = matches(KotlinIdentifierRegex) && any { it != '_' }

/**
 * The simple name of the type the property [jsonName] declares inline, when nothing else of its class has a say
 * ([nestedTypeNames]): its words in PascalCase, `CallerType` for `caller-type`. A name that starts with a symbol has no
 * letter there to capitalise, and the symbol is no part of an identifier: the name without it is capitalised, `Context`
 * for `@context`, `Template` for `$template`, `VrrpGroup` for `{vrrp_group}`. A name that starts with a digit is named
 * by [nestedTypeNames], which knows the class that declares the type.
 */
internal fun propertyTypeName(jsonName: String): String {
    val pascalCase = jsonName.toPascalCase()
    val identifier = sanitizeSimpleName(pascalCase)
    return if (identifier.first().isLowerCase()) identifier.replaceFirstChar(Char::uppercase) else pascalCase
}

/** Whether the type of the property [jsonName] is named by its first letter, capitalised: no symbol or digit is first. */
private fun String.startsWithLetter(): Boolean = toPascalCase().firstOrNull()?.let { it in 'A'..'Z' } == true

/** Whether this model is, or is a list or a map of, a type that is declared at [context] or under it. */
private fun Model.declaresTypeUnder(context: NamingContext): Boolean = when (this) {
    is Model.Reference -> false
    is Model.Collection -> inner.declaresTypeUnder(context)
    is Model.Dictionary -> inner.declaresTypeUnder(context)
    is Model.ContextHolder ->
        this.context.head == context.head && this.context.nested.take(context.nested.size) == context.nested
    else -> false
}

/**
 * The simple names of the types the properties of this object declare inline (an object, an enum, a union, the items
 * of an array) that are not [propertyTypeName] of their JSON name, by that JSON name. [owner] is the simple name of the
 * class of this object, which declares those types. A class never has a property and a nested type of one name, which
 * Kotlin does not allow, and a nested type is always a capitalised identifier:
 *
 * 1. The types of properties that have one Kotlin name ([propertyNames]) would have one name too (`CallerType` for
 *    `caller-type` and `caller_type`): those that do are named after the Kotlin name of their property instead
 *    (`CallerType` and `Caller_type`; `AtContext` and `Context` for `@context` and `context`).
 * 2. A type whose property starts with a letter keeps its name.
 * 3. A property that starts with a digit has no letter to capitalise (`0`, `14`, a UUID), and the name of its type
 *    would be the name of the property, `_0`: the type is named with the class that declares it, `Hours0` in `Hours`.
 * 4. A property that starts with a symbol is named without it, capitalised ([propertyTypeName]). When that name is
 *    taken, by another type or by a property, `@` is spelled `At` and `$` is spelled `Dollar`.
 *    A property without a letter or digit has no name of its own: its type is named after the name the property is
 *    generated as, `Property0` for `property0` ([propertyNames]).
 * 5. A type that still has the name of a property or of another of these types gets the first free number from 2.
 *    That is the type of a property that keeps a capitalised JSON name as it is written (`Foo` next to `FOO`, the
 *    first rule of [propertyNames]): `val Foo: Foo2`.
 *
 * A class without properties of one Kotlin name, and without a property that starts with a digit or a symbol, has no
 * entry: its types are named as they always were.
 */
internal fun Model.Object.nestedTypeNames(owner: () -> String): Map<String, String> {
    val names = propertyNames()
    if (names.collisions.isEmpty() && properties.keys.all { it.startsWithLetter() }) return emptyMap()

    val typeNames = mutableMapOf<String, String>()
    names.collisions.forEach { collision ->
        val byTypeName = collision.allocated.groupBy { sanitizeSimpleName(propertyTypeName(it.first)) }
        val takenTypes = byTypeName.filterValues { it.size == 1 }.keys.toMutableSet()
        byTypeName.values.filter { it.size > 1 }.flatten().forEach { [jsonName, kotlinName] ->
            val preferred = sanitizeSimpleName(kotlinName.replaceFirstChar(Char::uppercase))
            typeNames[jsonName] = freeNestedName(preferred, takenTypes).also(takenTypes::add)
        }
    }
    fun current(jsonName: String): String = typeNames[jsonName] ?: sanitizeSimpleName(propertyTypeName(jsonName))

    val propertyNames = properties.keys.mapTo(mutableSetOf()) { names[it].unescapeBackticks() }
    val inline = properties.filter { [jsonName, property] ->
        property.model.declaresTypeUnder(context.nest(NamingContext.ObjectProperty(jsonName)))
    }.keys
    val [kept, renamed] = inline.partition { jsonName ->
        jsonName.startsWithLetter() && current(jsonName).first().isUpperCase() && current(jsonName) !in propertyNames
    }
    val taken = kept.mapTo(mutableSetOf(), ::current)
    val located = names.located.toMap()
    renamed.forEach { jsonName ->
        val rest = located[jsonName] ?: current(jsonName).trimStart('_')
        val capitalised = rest.replaceFirstChar(Char::uppercase)
        val candidates = listOfNotNull(
            when {
                rest.isEmpty() -> null
                rest.first().isDigit() -> owner() + rest
                else -> capitalised
            },
            jsonName.firstOrNull()?.let(SymbolWords::get)?.let { word -> word.replaceFirstChar(Char::uppercase) + capitalised },
        )
        val name = candidates.firstOrNull { it !in taken && it !in propertyNames }
            ?: freeNestedName(candidates.firstOrNull() ?: "Unnamed", taken + propertyNames)
        taken += name
        typeNames[jsonName] = name
    }
    return typeNames.filter { [jsonName, name] -> name != sanitizeSimpleName(propertyTypeName(jsonName)) }
}

/**
 * The names of the inline types of the properties of the objects of these models that are not named after the JSON name
 * of their property ([nestedTypeNames]), by the context of the object: [RenderConfig.propertyTypeNames]. [config] has
 * the names of the schemas, which the types of a property that starts with a digit are named with.
 */
internal fun List<Model.Object>.propertyTypeNames(config: RenderConfig): Map<NamingContext, Map<String, String>> {
    val typeNames = mutableMapOf<NamingContext, Map<String, String>>()
    // The class of an object is named before the classes it declares, which may be named with it (`Hours1`, `Hours12`).
    val naming = config.copy(propertyTypeNames = typeNames)
    sortedBy { it.context.nested.size }.forEach { model ->
        val renamed = model.nestedTypeNames { model.context.toClassName(naming).simpleName }
        if (renamed.isNotEmpty()) typeNames[model.context] = renamed
    }
    return typeNames.toMap()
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

/**
 * A warning for each property whose JSON name has no letter or digit and that is generated as `property0`
 * ([propertyNames]): the class, the name of the document, under which it is serialized, and the Kotlin name.
 */
internal fun List<Model.Object>.propertyNameWithoutIdentifierDiagnostics(config: RenderConfig): List<GenerationDiagnostic> =
    flatMap { model ->
        val owner = model.context.toClassName(config).simpleNames.joinToString(".")
        model.propertyNames().located.map { [jsonName, kotlinName] ->
            "Class $owner: property '$jsonName' is generated as '$kotlinName': the name has no letter or digit, so the " +
                "property is named 'property' and its position among such properties of the class. It is serialized " +
                "as '$jsonName'."
        }
    }.distinct().map { GenerationDiagnostic(GenerationDiagnosticSeverity.Warning, it) }

/** `'a' and 'b'`, `'a', 'b' and 'c'`. */
private fun List<String>.quotedList(): String =
    dropLast(1).joinToString(", ") { "'$it'" } + " and '${last()}'"
