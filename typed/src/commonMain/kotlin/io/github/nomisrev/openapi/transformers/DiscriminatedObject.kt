@file:Suppress("TooManyFunctions")

package io.github.nomisrev.openapi.transformers

import io.github.nomisrev.openapi.pipeline.plugins.composite.unionBranchesOnlyConstrain
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.effectiveMaximum
import io.github.nomisrev.openapi.effectiveMinimum
import io.github.nomisrev.openapi.enumLikeValues
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import io.github.nomisrev.openapi.enumMembers
import io.github.nomisrev.openapi.merge
import io.github.nomisrev.openapi.mergeMaximumBound
import io.github.nomisrev.openapi.mergeMinimumBound
import io.github.nomisrev.openapi.mergeMultipleOf
import io.github.nomisrev.openapi.mergePattern
import io.github.nomisrev.openapi.parser.AdditionalProperties
import io.github.nomisrev.openapi.parser.AdditionalProperties.Allowed
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.parser.Schema.Type
import io.github.nomisrev.openapi.pipeline.plugins.implicit.isImplicitCollection
import io.github.nomisrev.openapi.registry.AllOfNullability
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.ResolvedSchema
import io.github.nomisrev.openapi.registry.allOfNullability
import io.github.nomisrev.openapi.registry.combine
import io.github.nomisrev.openapi.registry.description
import io.github.nomisrev.openapi.registry.isNonStructural
import io.github.nomisrev.openapi.registry.isObjectWithDiscriminator
import io.github.nomisrev.openapi.registry.peek
import io.github.nomisrev.openapi.registry.schemaName
import io.github.nomisrev.openapi.registry.ReferenceSiblings
import io.github.nomisrev.openapi.registry.valueShape
import kotlin.collections.component1
import kotlin.collections.component2

/**
 * The case of a discriminated hierarchy that the schema [name] (this) is, or `null` when it extends no discriminated
 * base. It is the case [toDiscriminatedObject] generates for it in its top-most discriminated base, the one furthest up
 * its `allOf`s (an intermediate parent with a discriminator of its own is a case of the top as well): named by its tag
 * in the mapping, or by its schema name when the mapping does not list it (the implicit mapping), lists it under
 * several tags, or the base has no mapping ([caseName]).
 */
@Suppress("UnsafeCallOnNullableType")
context(scope: Registry.Scope)
suspend fun Schema.discriminatedSubtypeOrNull(context: SchemaContext, name: String): NamingContext? {
    val ref = "#/components/schemas/$name"
    val visited = mutableSetOf(ref)
    var level = allOf.orEmpty().filterIsInstance<ReferenceOr.Reference>().filter { visited.add(it.ref) }
    var top: ReferenceOr.Reference? = null
    while (level.isNotEmpty()) {
        top = level.firstOrNull { it.isObjectWithDiscriminator() } ?: top
        level = level.flatMap { parent -> parent.peek().allOf.orEmpty().filterIsInstance<ReferenceOr.Reference>() }
            .filter { visited.add(it.ref) }
    }
    val base = top ?: return null
    val tags = base.peek().discriminator!!.mapping.orEmpty().filterValues { it == ref }.keys.toList()
    return NamingContext(
        NamingContext.Reference(base.ref.schemaName(), context),
        listOf(NamingContext.DiscriminatedObjectCase(caseName(tags, name)))
    )
}

/**
 * The name of the case of the schema [schemaName] that the mapping selects by [tags]: its tag, or the schema name when
 * the mapping selects it under none (the implicit mapping) or several. A case of several tags has the discriminator
 * property, an enum of them ([tagProperty]).
 */
private fun caseName(tags: List<String>, schemaName: String): String = tags.singleOrNull() ?: schemaName

/** The discriminator property of a case the mapping selects under several [tags]: one of them, required. */
private fun tagProperty(tags: List<String>): ReferenceOr<Schema> =
    ReferenceOr.Value(Schema(type = Type.Basic.String, enum = tags.map(::JsonPrimitive)))

@Suppress("UnsafeCallOnNullableType")
context(scope: Registry.Scope)
suspend fun ResolvedSchema.toDiscriminatedObject(context: SchemaContext): Model.DiscriminatedObject {
    val discriminator = requireNotNull(schema.discriminator) { "Discriminator required for discriminated object" }
    // Without a mapping every tag is the schema name of a subtype, the implicit mapping (see [ImplicitMapping]).
    val mapping = discriminator.mapping.orEmpty()
    val implicit = mapping.isEmpty()
    require(this is ResolvedSchema.Reference) { "Expected reference for discriminated object" }

    val self = "#/components/schemas/${reference.name}"
    // The tag selects a schema by the explicit mapping, or by the name of a schema that extends the base (the implicit
    // mapping, which explicit entries add to). The base is a case of its own only when the mapping lists it.
    val mappings = mapping.filterValues { it != self } + implicitSubtypes(self, mapping.values.toSet())
    // A schema can be selected by several tags: it is one case, which keeps the tag as a property.
    val tagsOf = mappings.entries.groupBy({ it.value }, { it.key })
    val selfTags = mapping.filterValues { it == self }.keys.toList()
    // OpenAPI 3.2: the schema of a value whose tag the mapping does not select, or that has none. A base without a
    // mapping has its own default already.
    val defaultRef = discriminator.defaultMapping
        ?.let { if (it.startsWith("#")) it else "#/components/schemas/$it" }
        ?.takeUnless { implicit }
        ?.takeIf { default ->
            val known = (default == self && selfTags.isEmpty()) || default in tagsOf
            if (!known) scope.registry().warn(
                "Discriminator of '${reference.name}': its `defaultMapping` '$default' is neither the base nor a " +
                    "schema that extends it; it is ignored, and a tag the mapping does not select is refused."
            )
            known
        }

    // A base without a mapping has cases that keep the discriminator property: the renderer exposes it when all do.
    val abstractProperties = properties(schema.properties!!, context)
        .filter { [name, prop] -> prop.model !is Model.FreeFormJson && (implicit || name != discriminator.propertyName) }

    val overrides = mutableListOf<Model.DiscriminatedObject.PropertyOverride>()
    // Without a mapping, the tag that confirms each case (by its name), or null for a case that does not confirm one.
    val confirmedTags = mutableMapOf<String, String?>()
    val subtypes = tagsOf.map { [ref, tags] ->
        val mappedName = tags.joinToString("', '")
        val name = name.nest(NamingContext.DiscriminatedObjectCase(caseName(tags, ref.schemaName())))
        val subtypeSchema = ReferenceOr.Reference(ref).peek()
        val parentClass = subtypeSchema.allOf.orEmpty().firstOrNull { it.isOrExtends(self) }
        if (parentClass == null) {
            scope.registry().warn(
                "Discriminator of '${reference.name}': the mapping '$mappedName' selects '${ref.schemaName()}', which " +
                    "does not extend '${reference.name}' through allOf; it is generated as a case with its own " +
                    "properties only."
            )
        }
        val [superRequired, superProps, origins, superLevels] =
            parentClass?.collectSuperTypeProperties(self, context, overrides)
                ?: SuperTypeProperties(emptyList(), emptyMap(), emptyMap(), emptyList())

        val peeked = subtypeSchema.declaredNextTo(parentClass, "'${ref.schemaName()}' (mapping '$mappedName')")
        val peekedProperties =
            peeked.properties.orEmpty().filter { [_, refOrSchema] -> refOrSchema.takeIf(context) != null }

        val merged =
            superProps.merge(peekedProperties) { property, inherited, declared ->
                overrideProperty(
                    PropertyDeclaration(ref.schemaName(), declared),
                    PropertyDeclaration(origins[property] ?: parentClass?.schemaName() ?: ref.schemaName(), inherited),
                    property,
                    overrides,
                )
            }
        // The default case keeps the property, for the tag it is read with. So does a case of a base without a mapping
        // whose tag is not confirmed, as its flat class has it.
        val isDefault = ref == defaultRef
        val keepsTag = isDefault || implicit && run {
            val declaredBySubtype = discriminator.propertyName in peekedProperties ||
                origins[discriminator.propertyName].let { it != null && it != reference.name }
            val tag = confirmedTag(
                ref.schemaName(),
                subtypeSchema,
                discriminator.propertyName,
                merged[discriminator.propertyName]?.takeIf { declaredBySubtype },
                schema.properties?.get(discriminator.propertyName),
            )
            confirmedTags[ref.schemaName()] = tag
            tag == null
        }
        val properties = merged.filter { [name, _] -> name != discriminator.propertyName || keepsTag }
            .let { if (tags.size > 1) mapOf(discriminator.propertyName to tagProperty(tags)) + it else it }

        ResolvedSchema.Value(
            name,
            peeked.copy(
                properties = properties,
                required = (superRequired + peeked.required + listOfNotNull(discriminator.propertyName.takeIf { tags.size > 1 }))
                    // An object without the tag is the default case.
                    .filterNot { isDefault && it == discriminator.propertyName },
                additionalProperties = (superLevels + (ref.schemaName() to peeked)).mergeAdditionalProperties(),
                discriminator = null,
            )
        )   // TODO: To remove 'resolveReference' make this toObject to work with resolveReference = false
            //  It's the only place where indirect recursion due to subtype relationship is broken and results in OOM
            .let {
                it.toObject(context, properties)
//                scope.registry().engine.transform(scope, scope.registry(), it, context, false) as Model.Object
            }
    }

    val implicitMapping = if (implicit) implicitMapping(confirmedTags) else null
    val ownCase = when {
        implicitMapping != null -> implicitDefaultCase(implicitMapping.default, context)
        defaultRef == self -> implicitDefaultCase(DefaultCaseName, context, optional = discriminator.propertyName)
        else -> selfCase(selfTags, discriminator.propertyName, abstractProperties, context)
    }
    val defaultCase = when (defaultRef) {
        null -> null
        self -> DefaultCaseName
        else -> caseName(tagsOf.getValue(defaultRef), defaultRef.schemaName())
    }

    return Model.DiscriminatedObject(
        name,
        abstractProperties,
        listOfNotNull(ownCase) + subtypes,
        description(),
        schema.title,
        discriminator.propertyName,
        isNullable,
        // An intermediate subtype's override is found again for each subtype that extends it.
        overrides.distinct(),
        caseTags = (tagsOf.mapKeys { [ref, tags] -> caseName(tags, ref.schemaName()) } +
            listOfNotNull(selfTags.takeIf { it.isNotEmpty() }?.let { selfCaseName(it) to it }))
            .filterValues { it.size > 1 } +
            confirmedTags.mapNotNull { [case, tag] -> tag?.takeIf { it != case }?.let { case to listOf(it) } },
        implicitMapping = implicitMapping,
        defaultCase = defaultCase,
    )
}

/** The name of the case of the base itself, as a default. */
private const val DefaultCaseName = "Default"

/**
 * The tag that confirms the case of subtype [schemaName] of a base without a mapping, or null when its schemas leave
 * the tag open. Every source of a confirmed tag is read here, in order:
 *  - the one value of the discriminator property [propertyName] as the subtype declares it, [declared] (its
 *    declarations through its `allOf` chain and next to `allOf` merged, null when only the base declares it): a
 *    single-value `enum` or a `const`, which may differ from the schema name;
 *  - the first of the configured extensions ([Registry.discriminatorValueExtensions]) that the [subtype] carries
 *    ([extensionTag]), which may differ from the schema name too; when the property's one value differs from it, the
 *    property's wins, with a warning;
 *  - the schema name, when the base declares the property, [inBase], as an `enum` (inline or a `$ref`) that lists it.
 * A multi-value `enum` in the subtype is the type of its property, not a set of tags: it confirms nothing.
 */
context(scope: Registry.Scope)
private suspend fun ResolvedSchema.Reference.confirmedTag(
    schemaName: String,
    subtype: Schema,
    propertyName: String,
    declared: ReferenceOr<Schema>?,
    inBase: ReferenceOr<Schema>?,
): String? {
    val property = declared?.peek()?.enumLikeValues()?.singleOrNull()
    val extension = extensionTag(schemaName, subtype)
    if (property != null && extension != null && property != extension.second) {
        scope.registry().warn(
            "Discriminator of '${reference.name}' without mapping: '$schemaName' declares the tag '$property' as " +
                "'$propertyName' and '${extension.second}' as ${extension.first}; the base selects it by '$property'."
        )
    }
    return property
        ?: extension?.second
        ?: schemaName.takeIf { inBase?.peek()?.enumLikeValues()?.contains(schemaName) == true }
}

/**
 * The first configured extension ([Registry.discriminatorValueExtensions]) that names the tag of the subtype
 * [schemaName], by its name with the tag: on the [subtype]'s own schema object, else on one of its inline `allOf`
 * members. Not on a schema it refers to, nor on an inline member with a `discriminator`, an inlined parent (appcenter.ms
 * inlines its bases with their `x-ms-discriminator-value`): their tag is the parent's. A string is the tag, a number or
 * a boolean its text; any other value is no tag, ignored with a warning.
 */
context(scope: Registry.Scope)
private fun ResolvedSchema.Reference.extensionTag(schemaName: String, subtype: Schema): Pair<String, String>? {
    val names = scope.registry().discriminatorValueExtensions
    if (names.isEmpty()) return null
    val objects = listOf(subtype) + subtype.allOf.orEmpty().filterIsInstance<ReferenceOr.Value<Schema>>()
        .map { it.value }.filter { it.discriminator == null }
    return objects.asSequence()
        .flatMap { schema -> names.asSequence().mapNotNull { name -> schema.extensions[name]?.let { name to it } } }
        .mapNotNull { [name, value] ->
            val tag = (value as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content
            if (tag == null) {
                scope.registry().warn(
                    "Discriminator of '${reference.name}' without mapping: $name of '$schemaName' is $value, which is " +
                        "no tag; it is ignored."
                )
            }
            tag?.let { name to it }
        }
        .firstOrNull()
}

/**
 * How a base without a mapping selects its cases, from the tag that confirms each ([confirmedTags], by case name; null
 * for a case that confirms none), see [Model.DiscriminatedObject.ImplicitMapping]. Two cases that claim one tag are
 * resolved best effort, with a warning: a confirmed tag wins over the schema name of an unconfirmed case, and a tag
 * that several cases confirm selects none of them (the value goes on to the schema names, and to `Default`).
 */
context(scope: Registry.Scope)
private fun ResolvedSchema.Reference.implicitMapping(
    confirmedTags: Map<String, String?>,
): Model.DiscriminatedObject.ImplicitMapping {
    val unchecked = confirmedTags.filterValues { it == null }.keys
    val casesByTag = confirmedTags.entries.mapNotNull { [case, tag] -> tag?.let { it to case } }
        .groupBy({ it.first }, { it.second })
    val ambiguous = casesByTag.filterValues { it.size > 1 }
    ambiguous.forEach { [tag, cases] ->
        val names = cases.dropLast(1).joinToString("', '") + "' and '" + cases.last()
        scope.registry().warn(
            "Discriminator of '${reference.name}' without mapping: '$names' ${if (cases.size == 2) "both" else "all"} " +
                "have the tag '$tag'; the base selects ${if (cases.size == 2) "neither" else "none of them"} by it."
        )
    }
    (casesByTag - ambiguous.keys).forEach { [tag, cases] ->
        val case = cases.single()
        if (tag != case && tag in unchecked) {
            scope.registry().warn(
                "Discriminator of '${reference.name}' without mapping: '$case' has the tag '$tag', which is also the " +
                    "schema name of '$tag'; the base selects '$case' by it."
            )
        }
    }
    // The base's own case is `Default`, unless a subtype has that name (in any case, as Kotlin names differ by it).
    val default = generateSequence(1) { it + 1 }
        .map { if (it == 1) "Default" else "Default$it" }
        .first { name -> confirmedTags.keys.none { it.equals(name, ignoreCase = true) } }
    return Model.DiscriminatedObject.ImplicitMapping(default, unchecked, ambiguous.keys)
}

/**
 * The case [caseName] of a base without a mapping that is the base itself, which every tag no subtype claims selects:
 * the plain object the base is without subtypes, with all its properties (the discriminator too, as declared) and its
 * `additionalProperties`, and nothing checked.
 */
context(scope: Registry.Scope)
private suspend fun ResolvedSchema.Reference.implicitDefaultCase(
    caseName: String,
    context: SchemaContext,
    /** A property that the case does not require, whatever the base says: the discriminator of a default case. */
    optional: String? = null,
): Model.Object =
    ResolvedSchema.Value(
        name.nest(NamingContext.DiscriminatedObjectCase(caseName)),
        schema.copy(discriminator = null, description = null, title = null, required = schema.required - listOfNotNull(optional).toSet()),
    ).toObject(context, schema.properties!!)

fun Schema.isEmpty(): Boolean =
    properties.isNullOrEmpty() &&
            additionalProperties == null &&
            enumLikeValues().isNullOrEmpty() &&
            items == null &&
            anyOf.isNullOrEmpty() &&
            allOf.isNullOrEmpty() &&
            oneOf.isNullOrEmpty()

/*
 * This includes properties from intermediate parents, but intermediate parents are currently not generated.
 * See: BundleElement, LocalizableBundleElement, StateBundleElement in youtrack.json.
 * Where StateBundleElement is actually a subtype of LocalizableBundleElement that is a subtype of the top parent BundleElement.
 * In our current implementation StateBundleElement is just a child of BundleElement,
 * but in this function we ensure it also has the properties of `LocalizableBundleElement`.
 * As a downside, you cannot match on `LocalizableBundleElement` and also cover `StateBundleElement` but need to explicitly cover both.
 * This cannot conveniently be modeled in Kotlin,
 * and the additional boilerplate during 'when' is simpler than the more complex data structure.
 */
@Suppress("UnsafeCallOnNullableType")
context(scope: Registry.Scope)
private tailrec suspend fun ReferenceOr<Schema>.collectSuperTypeProperties(
    base: String,
    context: SchemaContext,
    overrides: MutableList<Model.DiscriminatedObject.PropertyOverride>,
    properties: SuperTypeProperties = SuperTypeProperties(emptyList(), emptyMap(), emptyMap(), emptyList())
): SuperTypeProperties {
    val parentSchema = peek()
    val parentName = schemaName()
    // An intermediate parent, mapped or not, is walked through to the base: its properties are the subtype's too.
    val superTypeOrNull =
        if (this is ReferenceOr.Reference && ref == base) null
        else parentSchema.allOf?.firstOrNull { it.isOrExtends(base) }
    return if (superTypeOrNull != null) {
        val schema = parentSchema.declaredNextTo(superTypeOrNull, "'$parentName'")
        val schemaProps = schema.properties.orEmpty()
            .filter { [_, refOrSchema] -> refOrSchema.takeIf(context) != null }

        superTypeOrNull.collectSuperTypeProperties(
            base,
            context,
            overrides,
            SuperTypeProperties(
                properties.required + schema.required,
                properties.properties.merge(schemaProps) { property, declared, inherited ->
                    overrideProperty(
                        PropertyDeclaration(properties.origins.getValue(property), declared),
                        PropertyDeclaration(parentName, inherited),
                        property,
                        overrides,
                    )
                },
                schemaProps.mapValues { parentName } + properties.origins,
                listOf(parentName to schema) + properties.levels,
            )
        )
    } else {
        SuperTypeProperties(
            properties.required + parentSchema.required,
            parentSchema.properties.orEmpty().merge(properties.properties) { property, inherited, declared ->
                overrideProperty(
                    PropertyDeclaration(properties.origins.getValue(property), declared),
                    PropertyDeclaration(parentName, inherited),
                    property,
                    overrides,
                )
            },
            parentSchema.properties.orEmpty().mapValues { parentName } + properties.origins,
            listOf(parentName to parentSchema) + properties.levels,
        )
    }
}

/** Whether this `allOf` member is the `$ref` [base], or a `$ref` that extends it ([extends]). */
context(scope: Registry.Scope)
private suspend fun ReferenceOr<Schema>.isOrExtends(base: String): Boolean =
    this is ReferenceOr.Reference && (ref == base || extends(ReferenceOr.Reference(base)))

/**
 * The component schemas that extend [base] through `allOf` and are not in its mapping ([mapped]), by their name: the
 * implicit mapping, whose tag is the schema name. In declaration order.
 */
context(scope: Registry.Scope)
private suspend fun implicitSubtypes(base: String, mapped: Set<String>): Map<String, String> =
    scope.registry().openAPI.components.schemas
        // A component that is only a `$ref` is another name for its target, which is the case: not one more.
        .filterValues { it !is ReferenceOr.Reference }.keys
        .map { name -> name to "#/components/schemas/$name" }
        .filter { [_, ref] -> ref != base && ref !in mapped }
        .filter { [_, ref] -> ReferenceOr.Reference(ref).extends(ReferenceOr.Reference(base)) }
        .toMap()

/**
 * Whether a component schema extends [base] (a `$ref`) through `allOf`, also through intermediate parents: a base
 * without a mapping is a hierarchy only then. Remembered per document, as every `allOf` walk asks it.
 */
context(scope: Registry.Scope)
internal suspend fun hasSubtypes(base: String): Boolean =
    scope.registry().hasSubtypes.getOrPut(base) {
        scope.registry().openAPI.components.schemas.keys.any { name ->
            val ref = "#/components/schemas/$name"
            ref != base && ReferenceOr.Reference(ref).extends(ReferenceOr.Reference(base))
        }
    }

/**
 * What this subtype (or intermediate parent) declares next to its [parent] in the hierarchy: every other `allOf`
 * member and the keywords next to `allOf`, merged as an `allOf` merges them. A value of the subtype validates against
 * all of them, whichever the discriminator selects it by. [owner] names the schema in an error.
 * Of the keywords next to `allOf` ([valueShape]) only `properties`, `required` and `additionalProperties` are read: a
 * case is an object, and `items` or `enum` next to it would make the merge fail where it is generated without them.
 */
context(scope: Registry.Scope)
private suspend fun Schema.declaredNextTo(parent: ReferenceOr<Schema>?, owner: String): Schema {
    val members = allOf.orEmpty().filter { it != parent }.map { it.peek() }
    val sibling = valueShape()?.copy(items = null, enum = null)?.takeUnless { it == Schema() }
    val declared = members + listOfNotNull(sibling)
    return try {
        declared.reduceOrNull { merged, member -> merged.merge(member) } ?: Schema()
    } catch (e: IllegalArgumentException) {
        throw e.wrap("The allOf members of $owner in a discriminated hierarchy are incompatible: ${e.message}")
    }
}

/**
 * The properties a discriminated subtype inherits through its parents in the discriminator mapping, the properties
 * they require, and for each property the schema whose declaration it is ([origins]), the most specific one. [levels]
 * are the parents by name, from the base down, each with what it declares next to its own parent ([declaredNextTo]),
 * the base with its own schema.
 */
private data class SuperTypeProperties(
    val required: List<String>,
    val properties: Map<String, ReferenceOr<Schema>>,
    val origins: Map<String, String>,
    val levels: List<Pair<String, Schema>>,
)

/**
 * The `additionalProperties` of a case whose levels of the hierarchy are these: the base, each intermediate parent and
 * the subtype by name, from the base down, each with what it declares next to its parent ([SuperTypeProperties.levels]).
 * A value of the subtype validates against every level, so it is their `allOf` merge, by the rules of a plain `allOf`
 * ([mergeObject]): a case and the flat class of the same schemas agree. The base's `true` opens every case, its schema
 * types their additional properties, and a closed level keeps the case closed, with the warnings of
 * [warnClosedAgainst]. Only the keys of the levels' properties take part: their declarations are merged as overrides
 * ([overrideProperty]). A level's `additionalProperties` that contradicts the one it inherits, so that no additional
 * property satisfies both, overrides it like a property's declaration does, with a warning: the more specific schema
 * says what its additional properties are.
 */
context(scope: Registry.Scope)
private suspend fun List<Pair<String, Schema>>.mergeAdditionalProperties(): AdditionalProperties? =
    map { [name, level] ->
        name to Schema(
            type = Type.Basic.Object,
            required = level.required,
            properties = level.properties?.mapValues { ReferenceOr.value(Schema()) },
            additionalProperties = level.additionalProperties,
        )
    }.reduce { [_, inherited], [name, level] ->
        name to try {
            inherited.merge(level)
        } catch (e: IllegalArgumentException) {
            if (e !is ContradictoryDeclarations && e !is UngeneratedIntersection) throw e
            scope.registry().warn(
                "'$name': additionalProperties ${level.additionalProperties?.toJson()} contradicts the " +
                    "additionalProperties it inherits (${inherited.additionalProperties?.toJson()}) in a " +
                    "discriminated hierarchy; its own is generated: ${e.message}"
            )
            inherited.copy(additionalProperties = null).merge(level)
        }
    }.second.additionalProperties

private fun AdditionalProperties.toJson(): String = when (this) {
    is Allowed -> value.toString()
    is AdditionalProperties.PSchema -> value.toJson()
}

/** Property [declaration] of schema [schema]. */
private class PropertyDeclaration(val schema: String, val declaration: ReferenceOr<Schema>)

private fun ReferenceOr<Schema>.schemaName(): String = when (this) {
    is ReferenceOr.Reference -> ref.schemaName()
    is ReferenceOr.Value<Schema> -> error("Expected a \$ref to a schema in the discriminator mapping, but got $value")
}

/**
 * Merges the declaration of [property] a discriminated subtype makes ([own]) with the one it inherits from a parent in
 * the discriminator mapping ([inherited]). A compatible declaration is merged as [combineProperty] merges any two.
 * One that contradicts the inherited declaration, so that no value satisfies both, overrides it like a subclass does:
 * the subtype's declaration is the property, and the override is recorded in [overrides] to be reported. YouTrack
 * declares `ActivityItem.added: {type: object}` as a placeholder that each subtype redeclares (`{type: array}`,
 * `{type: integer}`, a `$ref`). Outside a discriminated hierarchy such a contradiction is still rejected.
 */
context(ctx: Registry.Scope)
private suspend fun overrideProperty(
    own: PropertyDeclaration,
    inherited: PropertyDeclaration,
    property: String,
    overrides: MutableList<Model.DiscriminatedObject.PropertyOverride>,
): ReferenceOr<Schema> =
    try {
        inherited.declaration.combine(own.declaration)
    } catch (e: IllegalArgumentException) {
        // A redeclaration without a generated intersection overrides the inherited one, like a subclass.
        if (e !is ContradictoryDeclarations && e !is UngeneratedIntersection) {
            throw e.wrap("allOf members declare property '$property' incompatibly: ${e.message}")
        }
        overrides += Model.DiscriminatedObject.PropertyOverride(
            schema = own.schema,
            parent = inherited.schema,
            property = property,
            inherited = inherited.declaration.toJson(),
            declared = own.declaration.toJson(),
            reason = e.message.orEmpty(),
        )
        own.declaration
    }

private fun ReferenceOr<Schema>.toJson(): String = when (this) {
    is ReferenceOr.Reference -> $$"""{"$ref":"$$ref"}"""
    is ReferenceOr.Value<Schema> -> value.toString()
}

/**
 * Two declarations no value satisfies both of, such as `string` and `integer`, disjoint enums or different formats, as
 * opposed to a merge that fails for another reason. A union branch with such a declaration admits no value, so it is
 * not generated ([mergeCompositeUnion]).
 */
private class ContradictoryDeclarations(message: String, cause: Throwable? = null) :
    IllegalArgumentException(message, cause)

/**
 * Two declarations values satisfy both of, but whose intersection no generated type expresses: two unrelated unions or
 * recursive schemas. Unlike [ContradictoryDeclarations], a union branch with them admits values, so it is not dropped.
 */
private class UngeneratedIntersection(message: String, cause: Throwable? = null) :
    IllegalArgumentException(message, cause)

/** Prefixes this error with [message], keeping it a [ContradictoryDeclarations] or [UngeneratedIntersection]. */
private fun IllegalArgumentException.wrap(message: String): IllegalArgumentException = when (this) {
    is ContradictoryDeclarations -> ContradictoryDeclarations(message, this)
    is UngeneratedIntersection -> UngeneratedIntersection(message, this)
    else -> IllegalArgumentException(message, this)
}

/**
 * Merges the declarations of property [name] by two schemas an `allOf` combines. The property's value must validate
 * against both declarations, so the result is their intersection, independent of the order the members list them in:
 *  - two inline schemas are merged ([merge]): nullable only when both permit `null`, constraints intersect, and
 *    `format`, `enum`, `readOnly` and `writeOnly` of either apply.
 *  - a `$ref` stays that `$ref` when the inline schema only annotates, constrains or restates its type, and nullability
 *    agrees. Constraints of the inline schema cannot change the referenced type, so they are not represented.
 *    Otherwise the inline schema adds structure, or excludes `null` the referenced type permits, and the result is
 *    the inline merge of the referenced schema with it.
 *  - of two `$ref`s the one that extends the other (`allOf`, transitively) is kept, it validates against both.
 *    Two `$ref`s that do not extend one another are merged ([intersect]), rather than resolved by picking one.
 * Declarations no value satisfies, such as `string` and `integer`, are rejected.
 */
context(ctx: Registry.Scope)
private suspend fun combineProperty(
    name: String,
    first: ReferenceOr<Schema>,
    second: ReferenceOr<Schema>,
): ReferenceOr<Schema> =
    try {
        first.combine(second)
    } catch (e: IllegalArgumentException) {
        throw e.wrap("allOf members declare property '$name' incompatibly: ${e.message}")
    }

context(ctx: Registry.Scope)
private suspend fun ReferenceOr<Schema>.combine(
    other: ReferenceOr<Schema>,
): ReferenceOr<Schema> = when (this) {
    is ReferenceOr.Reference -> when (other) {
        is ReferenceOr.Value<Schema> -> combine(other.value)
        is ReferenceOr.Reference -> combine(other)
    }

    is ReferenceOr.Value<Schema> -> when (other) {
        is ReferenceOr.Reference -> other.combine(value)
        is ReferenceOr.Value<Schema> -> ReferenceOr.value(value.merge(other.value))
    }
}

context(ctx: Registry.Scope)
private suspend fun ReferenceOr.Reference.combine(value: Schema): ReferenceOr<Schema> {
    val target = peek()
    val keepsNullability = listOf(this).allOfNullability().permitsNull() ==
            listOf(this, ReferenceOr.value(value)).allOfNullability().permitsNull()
    return if (keepsNullability && value.restates(target) && !value.requiresOptionalPropertyOf(target)) {
        withAccess(value.readOnly, value.writeOnly)
    } else ReferenceOr.value(mergeTarget(target, value))
}

/**
 * Whether this schema, next to a `$ref` to [target], only restates it ([restates]) and requires no property [target]
 * leaves optional ([requiresOptionalPropertyOf]): the generated type of the `$ref` is the type of both.
 */
context(ctx: Registry.Scope)
internal suspend fun Schema.onlyRestates(target: Schema): Boolean =
    restates(target) && !requiresOptionalPropertyOf(target)

/**
 * Merges [own], the keywords next to `allOf` that say what a value looks like ([valueShape]), into this schema, the
 * merge of the `allOf` members, as the member after them: a value validates against all of them. [owner] names the
 * schema in warnings.
 *
 * A property [own] declares that contradicts a member's declaration of it, so that the merge fails, is the schema's
 * own declaration, as a subclass overrides one, with a warning: personio.de declares `CostCenters.value` an `array`
 * next to a member's `object`, sendgrid.com `last_event_time` a `string` next to an `integer`. Such documents were
 * generated before the keywords next to `allOf` were read, and still are. Keywords that cannot be merged otherwise
 * (`items` next to object members) are ignored, with a warning, and the result is null: the schema is its members.
 */
context(ctx: Registry.Scope)
internal suspend fun Schema.mergeDeclaredNextTo(own: Schema, owner: String): Schema? = try {
    val members = expandAllOf()
    try {
        members.merge(own)
    } catch (_: IllegalArgumentException) {
        val overridden = own.properties.orEmpty().mapNotNull { [property, declared] ->
            val inherited = members.properties?.get(property) ?: return@mapNotNull null
            try {
                // Only whether the declarations combine: the merge below combines them.
                @Suppress("RETURN_VALUE_NOT_USED")
                inherited.combine(declared)
                null
            } catch (e: IllegalArgumentException) {
                ctx.registry().warn(
                    "'$owner': property '$property' declared next to allOf (${declared.toJson()}) contradicts its " +
                        "declaration by an allOf member (${inherited.toJson()}); the schema's own declaration is " +
                        "generated: ${e.message}"
                )
                property to declared
            }
        }.toMap()
        members.copy(properties = members.properties?.mapValues { [property, inherited] -> overridden[property] ?: inherited })
            .merge(own)
    }
} catch (e: IllegalArgumentException) {
    val keywords = own.keywordsNextToAllOf().joinToString { "`$it`" }
    ctx.registry().warn("'$owner': $keywords next to allOf is ignored: ${e.message}")
    null
}

/**
 * The keywords next to `allOf` that are one more member of it: what says what a value looks like ([valueShape]), and
 * `type`, `format` and the constraints. `null` when there are none. `null` in a list of types is nullability, which
 * is read where the schema is modelled.
 */
internal fun Schema.declaredNextToAllOf(): Schema? = (valueShape() ?: Schema()).copy(
    type = nonNullType()?.takeUnless { it == Type.Array(emptyList()) },
    format = format,
    minimum = minimum,
    maximum = maximum,
    exclusiveMinimum = exclusiveMinimum,
    exclusiveMaximum = exclusiveMaximum,
    multipleOf = multipleOf,
    minLength = minLength,
    maxLength = maxLength,
    pattern = pattern,
    minItems = minItems,
    maxItems = maxItems,
    uniqueItems = uniqueItems,
    minProperties = minProperties,
    maxProperties = maxProperties,
).takeUnless { it == Schema() }

private fun Schema.keywordsNextToAllOf(): List<String> = ReferenceSiblings(this).shapeKeywords + listOfNotNull(
    "type".takeIf { type != null },
    "format".takeIf { format != null },
    "minimum".takeIf { minimum != null },
    "maximum".takeIf { maximum != null },
    "exclusiveMinimum".takeIf { exclusiveMinimum != null },
    "exclusiveMaximum".takeIf { exclusiveMaximum != null },
    "multipleOf".takeIf { multipleOf != null },
    "minLength".takeIf { minLength != null },
    "maxLength".takeIf { maxLength != null },
    "pattern".takeIf { pattern != null },
    "minItems".takeIf { minItems != null },
    "maxItems".takeIf { maxItems != null },
    "uniqueItems".takeIf { uniqueItems != null },
    "minProperties".takeIf { minProperties != null },
    "maxProperties".takeIf { maxProperties != null },
)

/**
 * [own], the keywords next to the `allOf` this schema is the merge of ([declaredNextToAllOf]), without a `type` that
 * says nothing the members do not: most documents repeat the type of the members there (`type: object`). A `type`
 * that narrows theirs (`integer` next to `number`), or that they do not give, stays. A `type` no value of the members
 * has is ignored with a warning, as `type` next to a `$ref` is, and its `format` with it: such a document is
 * generated as its members say. [owner] names the schema in the warning.
 */
context(ctx: Registry.Scope)
internal suspend fun Schema.withoutRestatedType(own: Schema, owner: String): Schema {
    val declared = own.type ?: return own
    val members = expandAllOf()
    val type = members.nonNullType() ?: when {
        members.isImplicitCollection() -> Type.Basic.Array
        members.isObjectLike() -> Type.Basic.Object
        // A union says its types branch by branch, which the merge reads.
        members.compositeUnionOrNull() != null -> return own.copy(type = null)
        else -> return own
    }
    return when (declared.commonWith(type)) {
        null -> {
            ctx.registry().warn(
                "'$owner': `type` next to allOf is ignored: no value is of type ${declared.describe()} and of the " +
                    "type of the allOf members, ${type.describe()}."
            )
            own.copy(type = null, format = null)
        }
        type -> own.copy(type = null)
        else -> own
    }
}

/**
 * Whether this schema requires a property that [target] declares but leaves optional, so the generated type of a
 * `$ref` to [target] cannot represent it. A `required` naming a property [target] does not declare adds no property,
 * as for a standalone object.
 */
context(ctx: Registry.Scope)
private suspend fun Schema.requiresOptionalPropertyOf(target: Schema): Boolean {
    if (required.isEmpty()) return false
    val expanded = target.expandAllOf()
    return required.any { it in expanded.properties.orEmpty() && it !in expanded.required }
}

context(ctx: Registry.Scope)
private suspend fun ReferenceOr.Reference.combine(other: ReferenceOr.Reference): ReferenceOr<Schema> {
    if (ref == other.ref) return withAccess(other.readOnly, other.writeOnly)
    val target = peek()
    val otherTarget = other.peek()
    val [specific, general] = when {
        target == otherTarget || extends(other) -> this to other
        other.extends(this) -> other to this
        else -> return intersect(other, target, otherTarget)
    }
    val keepsNullability = listOf(specific).allOfNullability().permitsNull() ==
            listOf(specific, general).allOfNullability().permitsNull()
    return if (keepsNullability) specific.withAccess(general.readOnly, general.writeOnly)
    else ReferenceOr.value(
        specific.mergeTarget(specific.peek(), general.peek()).let {
            it.copy(readOnly = it.readOnly.or(general.readOnly), writeOnly = it.writeOnly.or(general.writeOnly))
        }
    )
}

/**
 * The intersection of two `$ref`s that do not extend one another, whose schemas are [target] and [otherTarget]:
 *  - one schema under two names (equal but for annotations) is the later `$ref`, as an override of a discriminated
 *    subtype is the later declaration;
 *  - otherwise the merge of both schemas, which is the `$ref` whose schema it is (an enum and a subset of it is the
 *    subset), or an inline type, reported because neither name appears in the generated code.
 * Two unions are not merged (a branch that is in neither would be lost), nor two recursive schemas, whose intersection
 * is a recursive type that is not generated: both are rejected, as are schemas no value satisfies.
 */
context(ctx: Registry.Scope)
private suspend fun ReferenceOr.Reference.intersect(
    other: ReferenceOr.Reference,
    target: Schema,
    otherTarget: Schema,
): ReferenceOr<Schema> {
    val names = "${ref.schemaName()} and ${other.ref.schemaName()}"
    // The kept `$ref` is also `readOnly` or `writeOnly` when the other declaration is.
    fun ReferenceOr.Reference.keptNextTo(dropped: ReferenceOr.Reference, droppedSchema: Schema) = withAccess(
        dropped.readOnly.or(droppedSchema.readOnly),
        dropped.writeOnly.or(droppedSchema.writeOnly),
    )

    if (target.withoutAnnotations() == otherTarget.withoutAnnotations()) return other.keptNextTo(this, target)
    if (listOf(target, otherTarget).any { it.compositeUnionOrNull() != null || it.discriminator != null }) {
        throw UngeneratedIntersection(
            "$names do not extend one another, and one of them is a union (`oneOf`/`anyOf`) or has a " +
                "discriminator; their intersection is not generated."
        )
    }
    val pair = setOf(ref, other.ref)
    val intersecting = ctx.registry().intersecting
    if (!intersecting.add(pair)) {
        throw UngeneratedIntersection(
            "$names refer to themselves, so their intersection is a recursive type that is not generated."
        )
    }
    val merged = try {
        target.merge(otherTarget)
    } catch (e: IllegalArgumentException) {
        throw e.wrap("$names cannot be intersected: ${e.message}")
    } finally {
        intersecting.remove(pair)
    }
    return when (merged.withoutAnnotations()) {
        otherTarget.withoutAnnotations() -> other.keptNextTo(this, target)
        target.withoutAnnotations() -> keptNextTo(other, otherTarget)
        else -> {
            ctx.registry().warn(
                "allOf members declare one value as both `\$ref: ${ref}` and `\$ref: ${other.ref}`, which do not " +
                    "extend one another: it is generated as their intersection, an inline type."
            )
            ReferenceOr.value(
                merged.copy(
                    readOnly = merged.readOnly.or(readOnly).or(other.readOnly),
                    writeOnly = merged.writeOnly.or(writeOnly).or(other.writeOnly),
                )
            )
        }
    }
}

/**
 * The schema without the keywords that only annotate it: two schemas equal without them accept the same values and are
 * generated alike. `default` is not one of them, it is generated as a Kotlin default value.
 */
private fun Schema.withoutAnnotations(): Schema = copy(
    title = null,
    description = null,
    example = null,
    deprecated = null,
    externalDocs = null,
    xml = null,
    readOnly = null,
    writeOnly = null,
    nullable = nullable.takeIf { it == true },
)

context(ctx: Registry.Scope)
private suspend fun ReferenceOr.Reference.mergeTarget(target: Schema, value: Schema): Schema =
    try {
        target.merge(value).let { it.copy(readOnly = it.readOnly.or(readOnly), writeOnly = it.writeOnly.or(writeOnly)) }
    } catch (e: IllegalArgumentException) {
        throw e.wrap("${ref.schemaName()} cannot be intersected with $value: ${e.message}")
    }

/** Whether this `$ref` extends [other]: lists it as an `allOf` member, directly or through members it extends. */
context(ctx: Registry.Scope)
private suspend fun ReferenceOr.Reference.extends(
    other: ReferenceOr.Reference,
    visited: Set<String> = setOf(ref),
): Boolean = peek().allOf.orEmpty().filterIsInstance<ReferenceOr.Reference>().any { member ->
    member.ref == other.ref || (member.ref !in visited && member.extends(other, visited + member.ref))
}

private fun ReferenceOr.Reference.withAccess(readOnly: Boolean?, writeOnly: Boolean?): ReferenceOr.Reference =
    copy(readOnly = this.readOnly.or(readOnly), writeOnly = this.writeOnly.or(writeOnly))

private fun Boolean?.or(other: Boolean?): Boolean? = if (this == true || other == true) true else this ?: other

private fun AllOfNullability.permitsNull(): Boolean = this == AllOfNullability.Permits

/**
 * Whether this schema, next to [target], only annotates, constrains or restates [target]'s type: it declares no
 * structure of its own (properties, items, an enum, composites) and its `type` and `format`, if any, are [target]'s.
 */
context(ctx: Registry.Scope)
private suspend fun Schema.restates(target: Schema): Boolean =
    properties == null &&
            additionalProperties == null &&
            items == null &&
            enumLikeValues() == null &&
            allOf.isNullOrEmpty() &&
            anyOf.isNullOrEmpty() &&
            oneOf.isNullOrEmpty() &&
            not == null &&
            discriminator == null &&
            (format == null || format == target.format) &&
            (nonNullType() == null || nonNullType() == target.nonNullType() ||
                    (nonNullType() == Type.Basic.Object && target.nonNullType() == null &&
                            target.isObjectLike(emptySet())))

/** Whether this schema describes objects, itself or through an `allOf` member, like `allOf: [{$ref: Pet}, {...}]`. */
context(ctx: Registry.Scope)
private suspend fun Schema.isObjectLike(visited: Set<String>): Boolean =
    isObjectLike() || allOf.orEmpty().any { member ->
        when (member) {
            is ReferenceOr.Reference -> member.ref !in visited && member.peek().isObjectLike(visited + member.ref)
            is ReferenceOr.Value<Schema> -> member.value.isObjectLike(visited)
        }
    }

private fun Schema.nonNullType(): Type? = when (val type = type) {
    is Type.Array -> type.types.filter { it != Type.Basic.Null }.let { it.singleOrNull() ?: Type.Array(it) }
    else -> type
}

/**
 * The name of the base's own case, which the mapping selects by [tags]: `Default` for its own schema name or several
 * tags, otherwise its tag.
 */
private fun ResolvedSchema.Reference.selfCaseName(tags: List<String>): String =
    tags.singleOrNull()?.takeIf { it != reference.name } ?: "Default"

/**
 * The case of a plain base, when the mapping lists the base itself (under [tags]): its [abstractProperties], its
 * `additionalProperties`, and the [discriminator] property, an enum of its tags, when there are several.
 */
context(scope: Registry.Scope)
private suspend fun ResolvedSchema.Reference.selfCase(
    tags: List<String>,
    discriminator: String,
    abstractProperties: Map<String, Model.Object.Property>,
    context: SchemaContext,
): Model.Object? {
    if (tags.isEmpty()) return null
    val selfName = name.nest(NamingContext.DiscriminatedObjectCase(selfCaseName(tags)))
    val tagProperty =
        if (tags.size == 1) emptyMap()
        else ResolvedSchema.Value(selfName, Schema(required = listOf(discriminator)))
            .properties(mapOf(discriminator to tagProperty(tags)), context)
    return Model.Object(
        selfName,
        null,
        null,
        tagProperty + abstractProperties,
        ResolvedSchema.Value(selfName, Schema(additionalProperties = schema.additionalProperties))
            .additionalProperties(context),
        isNullable
    )
}

/**
 * Merges two schemas an `allOf` combines. An instance validates against `allOf` only when it validates against every
 * member, so the merge permits `null` only when neither schema excludes it and one permits it ([allOfNullability]):
 * a `nullable` member next to a non-null one is non-null. Both are merged without their `null` (`nullable`, a `"null"`
 * type, a `null` branch), and the result is `nullable` exactly when the merge permits `null`.
 * Likewise a property is required when either schema requires it, also when the other one declares it: the merged
 * `required` is the union of both, whichever schema lists it first. The merged `x-` keywords ([Schema.extensions]) are
 * those of both too, [other]'s winning a clash; schemas that differ only in them merge as the same schema.
 */
context(ctx: Registry.Scope)
suspend fun Schema.merge(other: Schema): Schema = merge(other, emptySet())

/**
 * [merge], while the `allOf` of each of [expanding] is being merged: a member that is one of them is the schema being
 * defined, which adds nothing to itself ([expandAllOf]).
 */
context(ctx: Registry.Scope)
private suspend fun Schema.merge(other: Schema, expanding: Set<Schema>): Schema {
    val extensions = extensions + other.extensions
    if (withoutExtensions() == other.withoutExtensions()) return copy(extensions = extensions)
    warnDifferentDefaults(other)
    val permitsNull = listOf(allOfNullability(), other.allOfNullability()).combine() == AllOfNullability.Permits
    val left = withoutNull()
    val right = other.withoutNull()
    // `withoutNull` can unwrap `{allOf: [X], nullable: true}` to X, so the required of both forms apply.
    val merged = left.mergeNonNull(right, expanding)
    // And what the members of a member that is an `allOf` itself require, which only its merge knows.
    val required = (required + left.required + other.required + right.required + merged.required).distinct()
    return merged.copy(nullable = if (permitsNull) true else null, required = required, extensions = extensions)
}

private fun Schema.withoutExtensions(): Schema = copy(extensions = emptyMap())

/**
 * `default` is an annotation: members that give different defaults do not contradict each other, so the `allOf` is
 * generated, but with one default, and the other is reported instead of dropped silently.
 */
context(ctx: Registry.Scope)
private fun Schema.warnDifferentDefaults(other: Schema) {
    val first = default ?: return
    val second = other.default ?: return
    if (first != second) ctx.registry().warn(
        "Members of an allOf give different defaults, `default: $first` and `default: $second`. A generated value " +
            "has one default: the first of them that the merged schema allows."
    )
}

@Suppress("UnsafeCallOnNullableType")
context(ctx: Registry.Scope)
private suspend fun Schema.mergeNonNull(other: Schema, expanding: Set<Schema>): Schema = when {
    this == other -> this
    !allOf.isNullOrEmpty() || !other.allOf.isNullOrEmpty() -> mergeNestedAllOf(other, expanding)
    // Branches of `required` only constrain the object the members declare: they are no cases to merge with.
    unionBranchesOnlyConstrain() -> withoutConstraintBranches().mergeNonNull(other, expanding)
    other.unionBranchesOnlyConstrain() -> mergeNonNull(other.withoutConstraintBranches(), expanding)
    compositeUnionOrNull() != null || other.compositeUnionOrNull() != null -> mergeCompositeUnion(other, expanding)
    enumLikeValues()?.isNotEmpty() == true || other.enumLikeValues()?.isNotEmpty() == true -> mergeEnum(other, expanding)
    type != null && type == other.type -> when (type!!) {
        Type.Basic.Array -> mergeCommon(other)
            .mergeCollectionConstraints(other)
            .copy(items = let(items, other.items) { a, b -> a.combine(b) })

        Type.Basic.Object -> mergeObject(other)
        Type.Basic.Number -> mergeCommon(other).numberConstraints(other)
        Type.Basic.Boolean -> mergeCommon(other)
        Type.Basic.Integer -> mergeCommon(other).numberConstraints(other)
        Type.Basic.Null -> mergeCommon(other)
        Type.Basic.String -> mergeCommon(other).mergeTextConstraints(other)
        is Type.Array -> mergeCommon(other).mergeConstraints(other)
    }

    // A list of types permits each of them, so both members permit the types they have in common.
    type != null && other.type != null && (type is Type.Array || other.type is Type.Array) -> {
        val common = type!!.commonWith(other.type!!) ?: throw ContradictoryDeclarations(
            "No value is both of type ${type.describe()} and of type ${other.type.describe()}."
        )
        narrowTo(common).mergeNonNull(other.narrowTo(common), expanding)
    }

    // Every integer is a number, so only integers satisfy both; the number's format (float, double) does not apply.
    type == Type.Basic.Integer && other.type == Type.Basic.Number ->
        mergeNonNull(other.copy(type = type, format = null), expanding)

    type == Type.Basic.Number && other.type == Type.Basic.Integer ->
        copy(type = other.type, format = null).mergeNonNull(other, expanding)

    isObjectLike() && other.isObjectLike() -> mergeObject(other)
    isNonStructural() -> other.mergeCommon(this).mergeConstraints(this)
    other.isNonStructural() -> mergeCommon(other).mergeConstraints(other)
    // `additionalProperties` that only opens or closes the keys of an object constrains no value of another type.
    other.onlyOpensOrClosesObjects() && type?.permitsObject() == false ->
        mergeNonNull(other.copy(additionalProperties = null), expanding)
    onlyOpensOrClosesObjects() && other.type?.permitsObject() == false ->
        copy(additionalProperties = null).mergeNonNull(other, expanding)
    // A schema without `type` that shapes values (`items`, `properties`) is merged as the type it is modelled as.
    type == null || other.type == null -> {
        val implied = impliedType()
        val otherImplied = other.impliedType()
        if (implied is Type.Basic && otherImplied is Type.Basic && implied != otherImplied &&
            setOf(implied, otherImplied) != setOf(Type.Basic.Integer, Type.Basic.Number)
        ) {
            throw ContradictoryDeclarations(
                "No value is both of type ${typeDescription(implied)} and of type ${other.typeDescription(otherImplied)}."
            )
        }
        copy(type = implied).mergeNonNull(other.copy(type = otherImplied), expanding)
    }

    else -> throw ContradictoryDeclarations(
        "No value is both of type ${type.describe()} and of type ${other.type.describe()}."
    )
}

/**
 * The type a schema without `type` is modelled as, like the implicit plugins do: `items` is an array
 * ([isImplicitCollection]), `properties` or `additionalProperties` an object. Only called for a schema that shapes
 * values and is no `enum` or composite, which [mergeNonNull] merges before, so it always implies one of them.
 */
private fun Schema.impliedType(): Type = type ?: when {
    isImplicitCollection() -> Type.Basic.Array
    isObjectLike() -> Type.Basic.Object
    else -> throw IllegalArgumentException("Cannot infer the type of $this.")
}

/** [type], and the keyword that implies it when this schema declares no `type` ([impliedType]). */
private fun Schema.typeDescription(type: Type): String {
    if (this.type != null) return type.describe()
    val keyword = when {
        isImplicitCollection() -> "items"
        properties != null -> "properties"
        else -> "additionalProperties"
    }
    return "${type.describe()} (implied by `$keyword`)"
}

/**
 * Whether this schema declares no type and no shape but `additionalProperties: true`, `false` or `{}` (`x-` keywords
 * aside): it only permits or forbids keys an object does not declare, so it constrains no value that is not an object.
 */
private fun Schema.onlyOpensOrClosesObjects(): Boolean {
    val keys = additionalProperties
    val opensOrCloses = keys is Allowed ||
        (keys is AdditionalProperties.PSchema && keys.value.valueOrNull()?.withoutExtensions() == Schema())
    return type == null && properties == null && items == null && opensOrCloses
}

private fun Type.basicTypes(): List<Type.Basic> = when (this) {
    is Type.Basic -> listOf(this)
    is Type.Array -> types
}

/**
 * The types both this and [other] permit, in the order of this, or `null` when they have none in common. Every
 * integer is a number, so `integer` is what `number` and `integer` have in common.
 */
private fun Type.commonWith(other: Type): Type? {
    val others = other.basicTypes()
    val common = basicTypes().mapNotNull { type ->
        when {
            type in others -> type
            type == Type.Basic.Number && Type.Basic.Integer in others -> Type.Basic.Integer
            type == Type.Basic.Integer && Type.Basic.Number in others -> Type.Basic.Integer
            else -> null
        }
    }.distinct()
    return when (common.size) {
        0 -> null
        1 -> common.single()
        else -> Type.Array(common)
    }
}

/** This schema with [common], the types it shares with another member; a number's format does not apply to an integer. */
private fun Schema.narrowTo(common: Type): Schema {
    val mine = type?.basicTypes().orEmpty()
    val numberToInteger = Type.Basic.Integer !in mine && Type.Basic.Integer in common.basicTypes()
    return copy(type = common, format = format.takeUnless { numberToInteger })
}

private fun Type.permitsObject(): Boolean = when (this) {
    is Type.Basic -> this == Type.Basic.Object
    is Type.Array -> Type.Basic.Object in types
}

private fun Type?.describe(): String = when (this) {
    is Type.Basic -> value
    is Type.Array -> types.joinToString(prefix = "[", postfix = "]") { it.value }
    null -> "any"
}

/**
 * This member of an `allOf` without its `oneOf` / `anyOf` of `required` only, which is the JSON Schema idiom for "at
 * least one of these properties" ([unionBranchesOnlyConstrain]): the merged object has every declared property, and
 * which of them must be present is not enforced, with a warning.
 */
context(ctx: Registry.Scope)
private fun Schema.withoutConstraintBranches(): Schema {
    val keyword = if (oneOf.isNullOrEmpty()) "anyOf" else "oneOf"
    val branches = listOfNotNull(oneOf, anyOf).flatten().mapNotNull { (it as? ReferenceOr.Value)?.value }
    ctx.registry().warn(
        "A member of an allOf has a `$keyword` that only lists required properties " +
            "(${branches.joinToString(" | ") { "[${it.required.joinToString()}]" }}), which is a constraint on the " +
            "object, not alternative types. The type has all declared properties; \"at least one of\" / " +
            "\"one of these property sets\" is not enforced by the generated type."
    )
    return copy(oneOf = null, anyOf = null)
}

context(ctx: Registry.Scope)
private suspend fun Schema.mergeNestedAllOf(other: Schema, expanding: Set<Schema>): Schema =
    expandAllOf(expanding).merge(other.expandAllOf(expanding), expanding)

/**
 * This schema with its `allOf` merged into it. A member that is one of [expanding], the schemas whose `allOf` is
 * being merged to get here, leads back to the schema being defined: `Base: {allOf: [Complex]}` next to
 * `Complex: {allOf: [Base, Nested]}`. A schema adds nothing to itself, so such a member is left out, with a warning,
 * and both are what their other members are.
 */
context(ctx: Registry.Scope)
private suspend fun Schema.expandAllOf(expanding: Set<Schema> = emptySet()): Schema {
    if (allOf.isNullOrEmpty()) return this
    val inner = expanding + this
    val members = allOf!!.mapNotNull { member ->
        val schema = member.peek()
        if (schema in inner) {
            val name = (member as? ReferenceOr.Reference)?.let { " (`\$ref: ${it.ref}`)" }.orEmpty()
            ctx.registry().warn(
                "A member of an allOf$name is an allOf that leads back to it. A schema adds nothing to itself, so " +
                    "that member is left out."
            )
            null
        } else schema.withoutUnionListing(this)
    }
    return (members + copy(allOf = null)).reduce { acc, schema -> acc.merge(schema, inner) }
}

/**
 * This member of the `allOf` of [child], without its `oneOf` / `anyOf` when that lists [child] as a branch: a base
 * that lists its children, each of which is an `allOf` of the base. The child satisfies the union by being one of its
 * branches, so for the child the base is its other keywords. Merged as it is, the base is the child is the base, and
 * so on.
 */
context(ctx: Registry.Scope)
internal suspend fun Schema.withoutUnionListing(child: Schema): Schema {
    val branches = listOfNotNull(oneOf, anyOf).flatten()
    if (branches.none { it is ReferenceOr.Reference && it.ref != "#" && it.isOrExtends(child, emptySet()) }) return this
    return copy(oneOf = null, anyOf = null)
}

/**
 * Whether this `$ref` is [child], or an `allOf` with a member that is: `Second: {allOf: [Third]}` listed by the base
 * that `Third` is an `allOf` of. The base lists `Third` through it.
 */
context(ctx: Registry.Scope)
private suspend fun ReferenceOr.Reference.isOrExtends(child: Schema, visited: Set<String>): Boolean {
    if (ref in visited) return false
    val schema = peek()
    return schema == child || schema.allOf.orEmpty().any { member ->
        member is ReferenceOr.Reference && member.isOrExtends(child, visited + ref)
    }
}

private enum class CompositeKind { OneOf, AnyOf }

private data class CompositeUnion(
    val kind: CompositeKind,
    val branches: List<ReferenceOr<Schema>>
)

private fun Schema.compositeUnionOrNull(): CompositeUnion? =
    when {
        !oneOf.isNullOrEmpty() -> CompositeUnion(CompositeKind.OneOf, oneOf!!)
        !anyOf.isNullOrEmpty() -> CompositeUnion(CompositeKind.AnyOf, anyOf!!)
        else -> null
    }

private fun Schema.isObjectLike(): Boolean =
    type == Type.Basic.Object || properties != null || additionalProperties != null

/** The unions of this schema: a value is one branch of its `oneOf` and one of its `anyOf`. */
private fun Schema.compositeUnions(): List<CompositeUnion> = listOfNotNull(
    oneOf?.takeIf { it.isNotEmpty() }?.let { CompositeUnion(CompositeKind.OneOf, it) },
    anyOf?.takeIf { it.isNotEmpty() }?.let { CompositeUnion(CompositeKind.AnyOf, it) },
)

/** One of the schemas a value of an `allOf` member is: the member itself, or one branch of each of its unions. */
private class Alternative(val description: String?, val schema: suspend () -> Schema)

/**
 * The schemas a value of this `allOf` member is one of. A member without a union is itself. A member with one is each
 * of its branches, or each pair of a `oneOf` and an `anyOf` branch, with the `properties` and `required` the member
 * declares next to them, which apply to every branch as they do for a union that is no member of an `allOf`. A branch
 * that cannot have them, such as a string, is that branch without them, with a warning.
 */
context(ctx: Registry.Scope)
private fun Schema.alternatives(expanding: Set<Schema>): List<Alternative> {
    val unions = compositeUnions()
    if (unions.isEmpty()) return listOf(Alternative(null) { this })
    val declaredNextTo = Schema(required = required, properties = properties).takeUnless { it == Schema() }
    val combinations = unions.fold(listOf(emptyList<Pair<String, ReferenceOr<Schema>>>())) { combinations, union ->
        val keyword = if (union.kind == CompositeKind.OneOf) "oneOf" else "anyOf"
        combinations.flatMap { combination ->
            union.branches.mapIndexed { index, branch ->
                val name = (branch as? ReferenceOr.Reference)?.let { " (`\$ref: ${it.ref}`)" }.orEmpty()
                combination + ("branch ${index + 1}$name of a `$keyword`" to branch)
            }
        }
    }
    return combinations.map { combination ->
        val description = combination.joinToString(" with ") { it.first }
        Alternative(description) {
            val branch = combination.map { it.second.peek() }.reduce { acc, schema -> acc.merge(schema, expanding) }
            if (declaredNextTo == null) branch
            else try {
                branch.merge(declaredNextTo, expanding)
            } catch (e: ContradictoryDeclarations) {
                ctx.registry().warn(
                    "${description.replaceFirstChar(Char::uppercase)} cannot have the properties declared next to " +
                        "it (${e.message?.removeSuffix(".")}). That case is generated without them."
                )
                branch
            }
        }
    }
}

context(ctx: Registry.Scope)
private suspend fun Schema.mergeCompositeUnion(other: Schema, expanding: Set<Schema>): Schema {
    // A branch no value of the other side satisfies admits no value: it is not generated, and that is reported.
    // Any other failure, an intersection that is not generated or a bug, is no fact about the branch and propagates.
    val dropped = mutableListOf<String>()
    val rightAlternatives = other.alternatives(expanding)
    val mergedBranches = alternatives(expanding).flatMap { left ->
        rightAlternatives.mapNotNull { right ->
            try {
                ReferenceOr.value(left.schema().merge(right.schema(), expanding))
            } catch (e: ContradictoryDeclarations) {
                val description = listOfNotNull(left.description, right.description).joinToString(" with ")
                dropped += "${description.replaceFirstChar(Char::uppercase)} has no value in common with the other " +
                    "allOf members (${e.message?.removeSuffix(".")})"
                null
            }
        }
    }.distinct()

    if (mergedBranches.isEmpty()) {
        throw ContradictoryDeclarations(
            "No branch of the union has a value in common with the other allOf members: ${dropped.joinToString("; ")}."
        )
    }
    dropped.forEach { reason ->
        ctx.registry().warn("$reason, so it admits no value and is not generated.")
    }
    if (mergedBranches.size == 1) return mergedBranches.single().peek()

    val kind =
        if ((compositeUnions() + other.compositeUnions()).any { it.kind == CompositeKind.AnyOf }) CompositeKind.AnyOf
        else CompositeKind.OneOf

    return Schema(
        title = title ?: other.title,
        description = description ?: other.description,
        default = default ?: other.default,
        oneOf = mergedBranches.takeIf { kind == CompositeKind.OneOf },
        anyOf = mergedBranches.takeIf { kind == CompositeKind.AnyOf }
    )
}

context(ctx: Registry.Scope)
private suspend fun Schema.mergeEnum(other: Schema, expanding: Set<Schema>): Schema {
    val leftValues = enumMembers()
    val rightValues = other.enumMembers()
    return when {
        leftValues != null && rightValues != null -> {
            val mergedValues = leftValues.filter { it in rightValues }
            if (mergedValues.isEmpty()) {
                throw ContradictoryDeclarations("Enum intersection is empty for allOf: $this, $other")
            }
            copy(enum = null, `const` = null).merge(other.copy(enum = null, `const` = null), expanding)
                .withEnum(mergedValues, default, other.default)
        }

        leftValues != null ->
            copy(enum = null, `const` = null).merge(other, expanding).withEnum(leftValues, default, other.default)

        rightValues != null -> other.mergeEnum(this, expanding)
        else -> error("Expected at least one enum when merging enums")
    }
}

/**
 * This schema, the merge of what the members say next to their `enum`, with the [values] it accepts: a value every
 * member lists is still no value of the `allOf` when it is not of the merged type, or outside its bounds, length or
 * pattern. A schema that is its own only member is generated with the values it lists, whatever its type and
 * constraints, so values are only left out when some remain: `enum: [1, 2]` for a `type: string` keeps both, and
 * when the constraints accept none of the values all are kept, with a warning.
 */
context(ctx: Registry.Scope)
private fun Schema.withEnum(values: List<JsonElement>, left: JsonElement?, right: JsonElement?): Schema {
    val ofType = values.filter { it is JsonNull || type?.permits(it) != false }
        .takeIf { kept -> kept.any { it !is JsonNull } } ?: values
    val accepted = ofType.filter { it is JsonNull || violatedBy(it).isEmpty() }
    val kept = if (accepted.any { it !is JsonNull }) accepted else {
        val violated = ofType.flatMap { violatedBy(it) }.distinct()
        if (violated.isNotEmpty()) ctx.registry().warn(
            "None of the enum values ${ofType.filter { it !is JsonNull }} of an allOf member satisfies what the " +
                "other members require (${violated.joinToString()}), so the allOf admits no value. It is generated " +
                "with the values as they are listed."
        )
        ofType
    }
    return copy(enum = kept, `const` = null, default = mergedEnumDefault(kept, left, right))
}

private fun Type.permits(value: JsonElement): Boolean = basicTypes().any { type ->
    when (type) {
        Type.Basic.Object -> value is JsonObject
        Type.Basic.Array -> value is JsonArray
        Type.Basic.Null -> value is JsonNull
        Type.Basic.String -> value is JsonPrimitive && value.isString
        Type.Basic.Boolean -> value is JsonPrimitive && !value.isString && value.booleanOrNull != null
        Type.Basic.Number -> value.numberOrNull() != null
        Type.Basic.Integer -> value.numberOrNull()?.let { it == floor(it) } == true
    }
}

private fun JsonElement.numberOrNull(): Double? =
    (this as? JsonPrimitive)?.takeIf { !it.isString && it.booleanOrNull == null }?.doubleOrNull

/** The constraints of this schema that [value] does not satisfy, as `keyword: value`. */
private fun Schema.violatedBy(value: JsonElement): List<String> = buildList {
    if (value is JsonPrimitive && value.isString) {
        val length = value.content.count { !it.isLowSurrogate() }
        minLength?.let { if (length < it) add("minLength: $it") }
        maxLength?.let { if (length > it) add("maxLength: $it") }
        pattern?.let { pattern ->
            // A pattern that is no regular expression here (the dialect is ECMA 262) is not held against a value.
            // What an invalid pattern throws differs per platform (a JavaScript `SyntaxError` is no `Exception`).
            val found = runCatching { Regex(pattern).containsMatchIn(value.content) }.getOrDefault(true)
            if (!found) add("pattern: $pattern")
        }
    }
    val number = value.numberOrNull() ?: return@buildList
    effectiveMinimum()?.let { bound ->
        if (number < bound.value || (bound.exclusive && number == bound.value)) {
            add((if (bound.exclusive) "exclusiveMinimum: " else "minimum: ") + bound.value)
        }
    }
    effectiveMaximum()?.let { bound ->
        if (number > bound.value || (bound.exclusive && number == bound.value)) {
            add((if (bound.exclusive) "exclusiveMaximum: " else "maximum: ") + bound.value)
        }
    }
    multipleOf?.takeIf { it > 0 }?.let { multipleOf ->
        val times = number / multipleOf
        if (abs(times - round(times)) > MULTIPLE_TOLERANCE * maxOf(1.0, abs(times))) add("multipleOf: $multipleOf")
    }
}

private const val MULTIPLE_TOLERANCE = 1e-9

private fun mergedEnumDefault(
    values: List<JsonElement>,
    left: JsonElement?,
    right: JsonElement?
): JsonElement? = sequenceOf(left, right).filterNotNull().firstOrNull { it in values }

fun Schema.mergeCommon(other: Schema): Schema = copy(
    type = type ?: other.type,
    format = mergeFormat(format, other.format),
    description = description ?: other.description,
    default = default ?: other.default,
    readOnly = readOnly.or(other.readOnly),
    writeOnly = writeOnly.or(other.writeOnly),
)

/**
 * The format of a value that has both formats. The format decides the generated type (`date-time` is an `Instant`,
 * `int32` an `Int`), so it is kept whichever schema declares it: an `int32` is also an `int64`, a `float` also a
 * `double`, and other formats that differ, such as `date` and `date-time`, no value has both of.
 */
private fun mergeFormat(format: String?, other: String?): String? = when {
    format == null || format == other -> other
    other == null -> format
    setOf(format, other) == setOf("int32", "int64") -> "int32"
    setOf(format, other) == setOf("float", "double") -> "float"
    else -> throw ContradictoryDeclarations("No value has both format '$format' and format '$other'.")
}

/** Intersects the constraints of [other], a schema that only constrains, with this one's. */
private fun Schema.mergeConstraints(other: Schema): Schema =
    numberConstraints(other)
        .mergeTextConstraints(other)
        .mergeObjectConstraints(other)
        .copy(
            minItems = let(minItems, other.minItems, ::maxOf),
            maxItems = let(maxItems, other.maxItems, ::minOf),
            uniqueItems = uniqueItems.or(other.uniqueItems),
        )

fun Schema.numberConstraints(other: Schema): Schema {
    val minimumBound = mergeMinimumBound(effectiveMinimum(), other.effectiveMinimum())
    val maximumBound = mergeMaximumBound(effectiveMaximum(), other.effectiveMaximum())

    return copy(
        minimum = minimumBound?.takeUnless { it.exclusive }?.value,
        exclusiveMinimum = minimumBound?.takeIf { it.exclusive }?.let {
            Schema.ExclusiveLimit.NumberValue(it.value)
        },
        maximum = maximumBound?.takeUnless { it.exclusive }?.value,
        exclusiveMaximum = maximumBound?.takeIf { it.exclusive }?.let {
            Schema.ExclusiveLimit.NumberValue(it.value)
        },
        multipleOf = mergeMultipleOf(multipleOf, other.multipleOf)
    )
}

fun Schema.mergeTextConstraints(other: Schema): Schema =
    copy(
        minLength = let(minLength, other.minLength, ::maxOf),
        maxLength = let(maxLength, other.maxLength, ::minOf),
        pattern = mergePattern(pattern, other.pattern)
    )

fun Schema.mergeObjectConstraints(other: Schema): Schema =
    copy(
        minProperties = let(minProperties, other.minProperties, ::maxOf),
        maxProperties = let(maxProperties, other.maxProperties, ::minOf)
    )

fun Schema.mergeCollectionConstraints(other: Schema): Schema =
    copy(
        minItems = let(minItems, other.minItems, ::maxOf),
        maxItems = let(maxItems, other.maxItems, ::minOf),
        uniqueItems = uniqueItems ?: false || other.uniqueItems ?: false
    )

context(ctx: Registry.Scope)
suspend fun Schema.mergeObject(other: Schema): Schema {
    val properties = properties.orEmpty().merge(other.properties.orEmpty()) { property, a, b ->
        combineProperty(property, a, b)
    }
    warnClosedAgainst(other)
    other.warnClosedAgainst(this)

    return mergeCommon(other)
        .mergeObjectConstraints(other)
        .copy(
            properties = properties,
            additionalProperties = additionalProperties.merge(other.additionalProperties)
        )
}

/**
 * Read literally, `additionalProperties: false` forbids every property this schema does not declare, also the ones
 * [other], another member of the `allOf`, declares: JSON Schema's `additionalProperties` only sees the properties next
 * to it. Generators for C# and Java close every class and extend it with `allOf`, and servers send the properties of
 * both, so they are generated (the `allOf` is read as an extension), with a warning. Additional properties of a schema
 * [other] allows are not generated, the object stays closed, as the closed member says.
 */
context(ctx: Registry.Scope)
private fun Schema.warnClosedAgainst(other: Schema) {
    if (additionalProperties != Allowed(false)) return
    val declared = properties.orEmpty().keys
    val closed = "An allOf member with `additionalProperties: false` declares only ${declared.sorted()}"
    val forbidden = other.properties.orEmpty().keys - declared
    if (forbidden.isNotEmpty()) {
        val required = forbidden.filter { it in other.required || it in this.required }.sorted()
        ctx.registry().warn(
            "$closed; another member declares ${forbidden.sorted()}" +
                (if (required.isNotEmpty()) " (required: $required)" else "") +
                ", which it forbids. They are generated, reading the allOf as an extension of the closed member."
        )
    }
    if (other.additionalProperties is AdditionalProperties.PSchema) {
        ctx.registry().warn(
            "$closed; another member allows additional properties of a schema, which it forbids. They are not " +
                "generated: the object stays closed."
        )
    }
}

private inline fun <A> let(a: A?, b: A?, block: (A, A) -> A): A? =
    if (a != null && b != null) block(a, b) else a ?: b

context(ctx: Registry.Scope)
private suspend fun AdditionalProperties?.merge(other: AdditionalProperties?): AdditionalProperties? =
    let(this, other) { a, b ->
        when (a) {
            is AdditionalProperties.PSchema -> when (b) {
                // `false` forbids every additional property, whatever the schema allows; `true` allows them all.
                is Allowed -> if (b.value) a else b
                is AdditionalProperties.PSchema -> AdditionalProperties.PSchema(a.value.combine(b.value))
            }

            is Allowed -> when (b) {
                is Allowed -> Allowed(a.value && b.value)
                is AdditionalProperties.PSchema -> if (a.value) b else a
            }
        }
    }

/**
 * The `$ref` of an `allOf` whose other members only annotate, constrain or restate it: such an `allOf` is that `$ref`,
 * so it is no schema to merge. Null when the members add structure, change what the `$ref` permits, or make it
 * `readOnly` or `writeOnly` (which the merge keeps, and the `$ref` alone would lose).
 */
context(ctx: Registry.Scope)
internal suspend fun List<ReferenceOr<Schema>>.restatedRefOrNull(): ReferenceOr.Reference? {
    val reference = filterIsInstance<ReferenceOr.Reference>().singleOrNull() ?: return null
    val others = filterIsInstance<ReferenceOr.Value<Schema>>()
    if (others.size != size - 1) return null
    if (reference.readOnly == true || reference.writeOnly == true) return null
    if (others.any { it.value.readOnly == true || it.value.writeOnly == true }) return null
    val target = reference.peek()
    val keepsNullability = listOf<ReferenceOr<Schema>>(reference).allOfNullability().permitsNull() ==
            allOfNullability().permitsNull()
    return reference.takeIf {
        keepsNullability && others.all { it.value.onlyRestates(target) }
    }
}
