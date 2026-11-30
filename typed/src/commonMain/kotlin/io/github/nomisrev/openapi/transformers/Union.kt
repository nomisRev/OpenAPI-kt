@file:Suppress("TooManyFunctions")

package io.github.nomisrev.openapi.transformers

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.isJsonPrimitiveEnum
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.UnionDispatch
import io.github.nomisrev.openapi.enumLikeValues
import io.github.nomisrev.openapi.enumMembers
import io.github.nomisrev.openapi.parser.AdditionalProperties
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.ResolvedSchema
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.registry.description
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.parser.Schema.Type
import io.github.nomisrev.openapi.pipeline.plugins.composite.singleBranch
import io.github.nomisrev.openapi.registry.peek
import io.github.nomisrev.openapi.pipeline.plugins.composite.hasUnionBranches
import io.github.nomisrev.openapi.pipeline.plugins.composite.unionBranchesOnlyConstrain
import io.github.nomisrev.openapi.registry.resolve
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.registry.schemaName
import io.github.nomisrev.openapi.registry.hasNullableMember
import io.github.nomisrev.openapi.registry.isNull
import io.github.nomisrev.openapi.toPascalCase

context(ctx: Registry.Scope)
suspend fun ResolvedSchema.union(
    context: SchemaContext,
    subtypes: List<ReferenceOr<Schema>>,
): Model {
    return buildOneOf(context, subtypes)
}

context(ctx: Registry.Scope)
suspend fun ResolvedSchema.buildOneOf(
    context: SchemaContext,
    subtypes: List<ReferenceOr<Schema>>,
): Model {
    constantsOrNull(subtypes)?.let { return collapsedUnion(singleBranch(ReferenceOr.value(it), context), subtypes) }
    val branches = withDeclaredNextTo(withTypeNextTo(withDefaultBranch(subtypes)))
    branches.single?.let { return collapsedUnion(singleBranch(it, context), subtypes) }
    val discriminator = resolveUnionDiscriminator(branches.declared)
    val dispatch = classifyDispatch(discriminator)
    val built = buildUnionCases(context, branches.declared, branches.modelled, discriminator, dispatch)
    built.single?.let { return collapsedUnion(it, subtypes) }
    val cases = built.cases.inheritingDeclaredNextTo(this, context)
    return Model.OneOf(
        name,
        cases,
        unionDefault(isNullable || subtypes.hasNullableMember()),
        description(),
        schema.title,
        dispatch,
        isNullable || subtypes.hasNullableMember()
    )
}

context(ctx: Registry.Scope)
suspend fun ResolvedSchema.buildAnyOf(
    context: SchemaContext,
    subtypes: List<ReferenceOr<Schema>>,
): Model {
    constantsOrNull(subtypes)?.let { return collapsedUnion(singleBranch(ReferenceOr.value(it), context), subtypes) }
    val combined = combiningBranchesThatCanBothHold(withTypeNextTo(withDefaultBranch(subtypes)))
    val branches = withDeclaredNextTo(combined)
    branches.single?.let { return collapsedUnion(singleBranch(it, context), subtypes) }
    // Every branch can hold with every other: the `anyOf` is the one object of them all.
    if (combined !== subtypes && combined.size == 1) return collapsedUnion(singleBranch(combined.single(), context), subtypes)
    val discriminator = resolveUnionDiscriminator(branches.declared)
    val dispatch = classifyDispatch(discriminator)
    val built = buildUnionCases(context, branches.declared, branches.modelled, discriminator, dispatch)
    built.single?.let { return collapsedUnion(it, subtypes) }
    val cases = built.cases.inheritingDeclaredNextTo(this, context)
    return Model.AnyOf(
        name,
        cases,
        unionDefault(isNullable || subtypes.hasNullableMember()),
        description(),
        schema.title,
        dispatch,
        isNullable || subtypes.hasNullableMember()
    )
}

/**
 * A union whose every branch is one value (`oneOf: [{const: a}, {const: b}, {const: 1}]`, or enums of one member)
 * admits what `enum: [a, b, 1]` does: that enum, so that both spellings are one type. `null` when a branch is more
 * than one value, is a `$ref`, or there are keywords next to the union that shape it.
 */
context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.constantsOrNull(subtypes: List<ReferenceOr<Schema>>): Schema? {
    if (schema.discriminator != null || !schema.properties.isNullOrEmpty() || schema.enumLikeValues() != null) return null
    val branches = subtypes.filterNot { it.peek().isNull() }
    if (branches.size < 2) return null
    val constants = branches.map { branch ->
        val inline = (branch as? ReferenceOr.Value<Schema>)?.value ?: return null
        val members = inline.enumMembers()?.singleOrNull() ?: return null
        val primitive = inline.type == null || inline.type in ConstantTypes
        // Only the value, and what says of which type it is: nothing else the enum would lose.
        if (!primitive || inline.copy(enum = null, `const` = null, type = null, description = null, title = null) != Schema()) return null
        inline.type to members
    }
    val type = (schema.type as? Type.Basic)?.takeIf { it in ConstantTypes } ?: constants.map { it.first }.distinct().singleOrNull()
    return Schema(type = type, enum = constants.map { it.second }.distinct())
}

private val ConstantTypes = setOf(Type.Basic.String, Type.Basic.Integer, Type.Basic.Number, Type.Basic.Boolean)

/**
 * The branches with the `type` declared next to the union, where it is one type that is no object: an inline branch
 * that says nothing about the type is of it (`type: string, oneOf: [{enum: [a, b]}, {format: uuid}]`), as the
 * keywords of a schema all apply. Without it such a branch is any JSON value. An object is given its `properties`
 * ([withDeclaredNextTo]); a branch with a type of its own, or that is a `$ref` or a composite, is left as it is.
 */
private fun ResolvedSchema.withTypeNextTo(subtypes: List<ReferenceOr<Schema>>): List<ReferenceOr<Schema>> {
    val type = (schema.type as? Type.Basic)?.takeIf { it != Type.Basic.Object && it != Type.Basic.Null } ?: return subtypes
    val typed = subtypes.map { branch ->
        val inline = (branch as? ReferenceOr.Value<Schema>)?.value
        if (inline == null || inline.type != null || !inline.allOf.isNullOrEmpty() ||
            !inline.oneOf.isNullOrEmpty() || !inline.anyOf.isNullOrEmpty()
        ) branch
        else ReferenceOr.value(inline.copy(type = type))
    }
    // The same list when nothing changed: the branches are compared by identity further on.
    return if (typed == subtypes) subtypes else typed
}

/**
 * A value validates against `anyOf` when it validates against one branch or more: `anyOf: [{properties: {a}},
 * {properties: {b}}]` admits `{"a": .., "b": ..}`, which `oneOf` does not. Object branches that can both hold for one
 * value are therefore one branch here: an object with the properties of each, where a property is required when
 * every one of them requires it, and is what any of them declares it to be. A sealed union of them would read such a
 * value as one case, which does not know the properties of the other.
 *
 * Branches exclude each other, and stay cases, when no value is both ([excludes]): a tag with other values, or a
 * property of another type. A closed branch (`additionalProperties: false`) stays a case too: a value that is also
 * another branch has only the properties it declares. A `discriminator` says that one branch holds. A branch that
 * is no object with properties of its own (a primitive, an array, a free-form object, a union) is left as it is.
 */
context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.combiningBranchesThatCanBothHold(
    subtypes: List<ReferenceOr<Schema>>,
): List<ReferenceOr<Schema>> {
    if (schema.discriminator != null) return subtypes
    val objects = subtypes.withIndex().mapNotNull { [index, branch] ->
        val peeked = branch.peek()
        if (peeked.isNull()) return@mapNotNull null
        val flat = try {
            peeked.withoutNull().flattenAllOfForUnionDiscriminator()
        } catch (_: IllegalArgumentException) {
            // An `allOf` that cannot be merged is reported where the branch is modelled.
            return@mapNotNull null
        }
        // A closed object has no property of another branch: a value that is also that branch is read whole as
        // either (github.com's protection rules).
        if (flat.declaresObject() && !flat.isClosed()) index to flat else null
    }
    if (objects.size < 2) return subtypes
    // The branches that can hold together, directly or through another branch.
    val groups = mutableListOf<MutableList<Pair<Int, Schema>>>()
    for (branch in objects) {
        val joined = groups.filter { group -> group.any { !it.second.excludes(branch.second) } }
        if (joined.isEmpty()) groups += mutableListOf(branch)
        else {
            val first = joined.first()
            joined.drop(1).forEach { first += it; groups.remove(it) }
            first += branch
        }
    }
    val together = groups.filter { it.size > 1 }
    if (together.isEmpty()) return subtypes
    val replaced = mutableMapOf<Int, ReferenceOr<Schema>?>()
    together.forEach { group ->
        val sorted = group.sortedBy { it.first }
        val names = sorted.map { [index, _] -> subtypes[index].branchName(index) }
        ctx.registry().warn(
            "Schema ${name.describe()}: its `anyOf` branches ${names.joinToString(", ")} can hold for one value " +
                "together, so they are generated as one type with the properties of each; a property is required " +
                "when every one of them requires it. Declare `oneOf` if a value is only ever one of them.",
            AnyOfCombinedCategory,
        )
        replaced[sorted.first().first] = ReferenceOr.value(sorted.map { it.second }.combined())
        sorted.drop(1).forEach { replaced[it.first] = null }
    }
    return subtypes.withIndex().mapNotNull { [index, branch] -> if (index in replaced) replaced[index] else branch }
}

/** The category of the warnings for `anyOf` branches that are generated as one type. */
const val AnyOfCombinedCategory: String = "anyof-combined"

private suspend fun ReferenceOr<Schema>.branchName(index: Int): String = when (this) {
    is ReferenceOr.Reference -> "'${ref.schemaName()}'"
    is ReferenceOr.Value<Schema> -> value.title?.let { "'$it'" } ?: "${index + 1}"
}

/** An object with properties of its own, and nothing else that says what it is. */
private fun Schema.declaresObject(): Boolean =
    !properties.isNullOrEmpty() && admitsObjects() && (type == null || type == Type.Basic.Object) &&
        oneOf.isNullOrEmpty() && anyOf.isNullOrEmpty() && allOf.isNullOrEmpty() && enumLikeValues() == null &&
        // A base with a discriminator is its subtypes.
        discriminator == null

/** Whether no value is both this object and [other]. */
context(ctx: Registry.Scope)
private suspend fun Schema.excludes(other: Schema): Boolean {
    val mine = properties.orEmpty()
    val theirs = other.properties.orEmpty()
    for (property in mine.keys.intersect(theirs.keys)) {
        // The property has to be there for its declarations to clash.
        if (property !in required && property !in other.required) continue
        val a = mine.getValue(property).peek()
        val b = theirs.getValue(property).peek()
        val valuesOfA = a.enumLikeValues()
        val valuesOfB = b.enumLikeValues()
        if (valuesOfA != null && valuesOfB != null && valuesOfA.intersect(valuesOfB.toSet()).isEmpty()) return true
        val typeOfA = a.type as? Type.Basic
        val typeOfB = b.type as? Type.Basic
        val numbers = setOf(Type.Basic.Integer, Type.Basic.Number)
        if (typeOfA != null && typeOfB != null && typeOfA != typeOfB && !(typeOfA in numbers && typeOfB in numbers)) return true
    }
    return false
}

/** Whether the object admits only the properties it declares (`additionalProperties: false`). */
private fun Schema.isClosed(): Boolean = additionalProperties == AdditionalProperties.Allowed(false)

/** The one object of object branches that can hold together, see [combiningBranchesThatCanBothHold]. */
private fun List<Schema>.combined(): Schema {
    val properties = linkedMapOf<String, MutableList<ReferenceOr<Schema>>>()
    forEach { branch -> branch.properties.orEmpty().forEach { [name, declared] -> properties.getOrPut(name) { mutableListOf() } += declared } }
    return Schema(
        type = Type.Basic.Object,
        properties = properties.mapValues { [_, declared] ->
            // Declared differently by two branches: the value is what either says.
            declared.distinct().let { it.singleOrNull() ?: it.oneEnumOrNull() ?: ReferenceOr.value(Schema(anyOf = it)) }
        },
        required = first().required.filter { name -> all { name in it.required } },
        additionalProperties = map { it.additionalProperties }.distinct().singleOrNull(),
    )
}

/** Enums that differ in their values only (webflow.com: the `status` each branch narrows): one enum of them all. */
private fun List<ReferenceOr<Schema>>.oneEnumOrNull(): ReferenceOr<Schema>? {
    val enums = map { (it as? ReferenceOr.Value<Schema>)?.value?.takeIf { schema -> schema.enum != null } ?: return null }
    if (enums.map { it.copy(enum = null) }.distinct().size != 1) return null
    return ReferenceOr.value(enums.first().copy(enum = enums.flatMap { it.enum.orEmpty() }.distinct()))
}

/**
 * The model of a union whose branches are all one case, see [mergeEqualCases]: that case is the type, with the
 * union's own description, title and nullability.
 */
context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.collapsedUnion(model: Model, subtypes: List<ReferenceOr<Schema>>): Model =
    model.with(
        description = description() ?: model.description,
        isNullable = model.isNullable || isNullable || subtypes.hasNullableMember(),
        title = schema.title ?: model.title,
    )

/**
 * The branches as they are modelled: each object branch with the `properties` and `required` declared next to the
 * union, as if it were `allOf: [<those keywords>, <the branch>]`.
 * The keywords of a schema all apply, so a value validates against them and against a branch: snyk.io's `results`
 * declare `issue` and `isFixed` next to `oneOf: [{projects}, {project}]`, and each case has them.
 *
 * A branch that already declares them stays what it is, a `$ref` included (vercel.com, atlassian.com), and so does a
 * branch that is no object, which `properties` say nothing about. A branch whose declarations cannot be merged with
 * them is left as it is too, with a warning: such a union was generated before the keywords next to it were read,
 * and still is.
 */
context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.withDeclaredNextTo(subtypes: List<ReferenceOr<Schema>>): UnionBranches {
    val nextTo = declaredNextTo()
    val properties = nextTo.properties.orEmpty()
    if (properties.isEmpty() && nextTo.required.isEmpty()) return UnionBranches(subtypes, subtypes)
    val declared = mutableListOf<ReferenceOr<Schema>>()
    val modelled = mutableListOf<ReferenceOr<Schema>>()
    val mergedInline = mutableListOf<Schema>()
    for (branch in subtypes) {
        val target = branch.peek()
        var own: Schema? = null
        val merged = if (target.isNull() || !target.withoutNull().admitsObjects()) null else try {
            val alone = Schema().merge(target)
            // Not `additionalProperties`: `false` next to the union would forbid what the branches declare
            // (atlassian.com). `required` alone applies to the properties the branch declares: one that names a
            // property of another branch (shipengine.com requires `shipment_id` and `shipment` of branches that
            // declare one each) is not a property to generate.
            own = if (properties.isNotEmpty()) Schema(required = nextTo.required, properties = properties)
            else Schema(required = nextTo.required.filter { it in alone.properties.orEmpty() })
            // Only whether they merge, and to what: the case is modelled from the `allOf`, as one written in the
            // document is.
            own.merge(target).takeUnless { it.sameObjectAs(alone) }
        } catch (e: IllegalArgumentException) {
            ctx.registry().warn(
                "Union ${name.describe()}: the properties declared next to its branches cannot be merged with " +
                    "a branch (${e.message}). That case is generated without them."
            )
            null
        }
        if (merged != null && branch is ReferenceOr.Value<Schema>) {
            // An inline branch that adds nothing another one does not is that one.
            if (mergedInline.any { it.sameObjectAs(merged) }) continue
            mergedInline += merged
        }
        declared += branch
        modelled += if (merged == null) branch
        else ReferenceOr.value(Schema(allOf = listOf(ReferenceOr.value(checkNotNull(own)), branch)))
    }
    return UnionBranches(declared, modelled)
}

/**
 * The `properties` and `required` that apply to every branch of this union: those declared next to it, and those of
 * the members of an `allOf` next to it, which is one more keyword that applies (shipengine.com:
 * `allOf: [{$ref: options}], oneOf: [{$ref: byId}, {$ref: byShipment}]`). Only those: a union next to an `allOf`
 * whose members declare no properties is not modelled as a union, see [isUnionNextToAllOf].
 */
context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.declaredNextTo(): Schema {
    val own = Schema(required = schema.required, properties = schema.properties)
    val members = schema.allOf.orEmpty().filterNot { it.peek().isNull() }
    if (members.isEmpty()) return own
    val merged = members.map { it.peek() }.reduce { acc, member -> acc.merge(member) }.merge(own)
    return Schema(required = merged.required, properties = merged.properties)
}

/**
 * Whether this schema, with an `allOf` next to its `oneOf` / `anyOf`, is the union: the `allOf` members declare
 * properties, which each case then has ([declaredNextTo]), and the branches are more than constraints of them.
 * Otherwise it is the `allOf`, as it is without the union.
 */
context(ctx: Registry.Scope)
internal suspend fun ResolvedSchema.isUnionNextToAllOf(): Boolean {
    val members = schema.allOf.orEmpty().filterNot { it.peek().isNull() }
    if (members.isEmpty() || !schema.hasUnionBranches() || schema.unionBranchesOnlyConstrain()) return false
    return try {
        members.map { it.peek() }.reduce { acc, member -> acc.merge(member) }.properties.orEmpty().isNotEmpty()
    } catch (_: IllegalArgumentException) {
        // The `allOf` reports its members that cannot be merged.
        false
    }
}

/**
 * The cases with the properties they inherit from next to the union ([Model.Object.inherited]): those every case has
 * with the type declared there. GitHub's check runs inherit `name` and `output`, not the `status` each branch narrows;
 * a property a branch only requires is inherited, as a case may require what the union leaves optional. The model of
 * an inherited property is the one of the union's own declaration, so an inline type (`output`) is one type named
 * after the union, not one of each case.
 *
 * A case that is a `$ref` to an object is a class of its own, which the case wraps: it inherits what it declares
 * with the very type declared next to the union ([Model.Union.Case.inherited]). An inline type is then one of each
 * class and no member, as the union cannot declare it once.
 */
context(ctx: Registry.Scope)
private suspend fun List<Model.Union.Case>.inheritingDeclaredNextTo(
    union: ResolvedSchema,
    context: SchemaContext,
): List<Model.Union.Case> {
    val declared = union.declaredNextTo().properties?.takeIf { it.isNotEmpty() } ?: return this
    val objects = map { case ->
        when (val model = case.model) {
            is Model.Object -> model.takeIf {
                model.context.head == union.name.head && model.context.nested.dropLast(1) == union.name.nested &&
                    model.context.nested.lastOrNull() is NamingContext.UnionCase && !model.isTransparentWrapper
            }
            is Model.Reference -> model.referencedObjectOrNull(context)
            else -> null
        } ?: return this
    }
    // A referenced class keeps its own types: only a property of the same named type is a member of them all.
    val byName = any { it.model is Model.Reference }
    fun Model.type(): String = if (byName) nestedShape(byName = true) else wireShape(byName = false)
    val own = union.properties(declared, context)
    val inherited = own.filter { [name, property] ->
        objects.all { case ->
            val model = case.properties[name]?.model ?: return@all false
            model.type() == property.model.type() &&
                model.isNullable == property.model.isNullable
        } &&
            // A nullable property is another Kotlin type when it is optional (absent, `null` or a value) than when
            // it is required: the cases must agree on it.
            (!property.model.isNullable || objects.map { it.properties.getValue(name).isRequired }.distinct().size == 1)
    }
    if (inherited.isEmpty()) return this
    return zip(objects) { case, model ->
        if (case.model is Model.Reference) case.copy(inherited = inherited.keys)
        else case.copy(
            model = model.copy(
                properties = model.properties.mapValues { [name, property] ->
                    inherited[name]?.let { property.copy(model = it.model) } ?: property
                },
                inherited = inherited.keys,
            )
        )
    }
}

/** The object this reference to a component is, or `null`: no object, or one that leads back to where it is used. */
context(ctx: Registry.Scope)
private suspend fun Model.Reference.referencedObjectOrNull(context: SchemaContext): Model.Object? {
    val head = this.context.head as? NamingContext.Reference ?: return null
    if (this.context.nested.isNotEmpty()) return null
    val model = ReferenceOr.schema(head.name).toModel(this.context, context) as? Model.Object
    return model?.takeUnless { it.isTransparentWrapper }
}

/**
 * The branches of a union: as [declared], which names and tags the cases, and as [modelled] ([withDeclaredNextTo]).
 * Inline branches that are one object with the properties next to the union are one branch.
 */
private class UnionBranches(val declared: List<ReferenceOr<Schema>>, val modelled: List<ReferenceOr<Schema>>) {
    /** The only branch left of several, an object with the properties next to the union: the union is that object. */
    val single: ReferenceOr<Schema>? get() = modelled.singleOrNull()?.takeIf { it !== declared.single() }
}

/** Whether both schemas declare the same properties, require the same ones and are as open. */
private fun Schema.sameObjectAs(other: Schema): Boolean =
    properties.orEmpty() == other.properties.orEmpty() &&
        required.toSet() == other.required.toSet() &&
        additionalProperties == other.additionalProperties

/** Whether a value of this schema can be an object: it has no `type`, or `object` is (one of) its `type`. */
private fun Schema.admitsObjects(): Boolean = when (val type = type) {
    null -> true
    is Type.Basic -> type == Type.Basic.Object
    is Type.Array -> Type.Basic.Object in type.types
}

private data class UnionDiscriminator(
    val propertyName: String,
    val caseValues: List<Set<String>>,
)

private val PreferredInferredDiscriminatorNames = listOf("type", "event", "role", "object", "kind", "\$type")

context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.resolveUnionDiscriminator(
    subtypes: List<ReferenceOr<Schema>>,
): UnionDiscriminator? {
    val uniqueSubtypes = subtypes.distinct()
    val explicit = schema.discriminator?.propertyName?.let { propertyName ->
        UnionDiscriminator(
            propertyName = propertyName,
            caseValues = uniqueSubtypes.map { subtype ->
                // The default case has no tag: any tag that selects no other case, and no tag, is its.
                if (isDefaultBranch(subtype)) emptySet() else schema.discriminator.discriminatorValueForSubtype(subtype)
            }
        )
    }
    // A mapping entry for a schema that is no branch: the union has no case for it.
    val branches = uniqueSubtypes.filterIsInstance<ReferenceOr.Reference>().map { it.ref.schemaRefNameOrSelf() }
    schema.discriminator?.mapping.orEmpty().forEach { [tag, target] ->
        if (branches.isNotEmpty() && target.schemaRefNameOrSelf() !in branches) {
            ctx.registry().warn(
                "Union ${name.describe()}: its discriminator maps '$tag' to '$target', which is no branch of the " +
                    "union. No case is generated for it, and a value with that tag is refused."
            )
        }
    }
    if (explicit != null) warnCasesWithoutRequiredTag(explicit, uniqueSubtypes)
    return explicit ?: uniqueSubtypes.inferTagOnlyDiscriminatorOrNull()
}

/**
 * OpenAPI 3.0 and 3.1 expect the discriminating property to be present, and 3.2 lets it be optional only with a
 * `defaultMapping`. A union whose every tag selects one case is read by its tag alone
 * ([UnionDispatch.NativeDiscriminator]), so an object without it is refused: reported for each case that does not
 * require the property, since the document says such an object is valid (decided 2026-11-21: the document, or an
 * overlay, says which it is). A union whose tags do not each select one case reads such an object.
 */
context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.warnCasesWithoutRequiredTag(
    discriminator: UnionDiscriminator,
    subtypes: List<ReferenceOr<Schema>>,
) {
    if (schema.discriminator?.defaultMapping != null) return
    if (classifyDispatch(discriminator) !is UnionDispatch.NativeDiscriminator) return
    subtypes.forEachIndexed { index, subtype ->
        val flat = try {
            subtype.peek().withoutNull().flattenAllOfForUnionDiscriminator()
        } catch (_: IllegalArgumentException) {
            return@forEachIndexed
        }
        if (discriminator.propertyName in flat.required) return@forEachIndexed
        ctx.registry().warn(
            "Union ${name.describe()}: the case ${subtype.branchName(index)} does not require the discriminator " +
                "'${discriminator.propertyName}'. An object without it is refused. Add " +
                "'${discriminator.propertyName}' to its `required`, or declare a `defaultMapping` (OpenAPI 3.2).",
            OptionalDiscriminatorCategory,
        )
    }
}

/** The category of the warnings for a case that does not require the discriminator of its union. */
const val OptionalDiscriminatorCategory: String = "optional-discriminator"

private fun classifyDispatch(discriminator: UnionDiscriminator?): UnionDispatch = when {
    discriminator == null -> UnionDispatch.Structural
    discriminator.caseValues.all { it.size == 1 } &&
            discriminator.caseValues.map { it.single() }.distinct().size == discriminator.caseValues.size ->
        UnionDispatch.NativeDiscriminator(discriminator.propertyName)

    else -> UnionDispatch.TaggedCustom(discriminator.propertyName)
}

context(ctx: Registry.Scope)
@Suppress("ReturnCount")
private suspend fun List<ReferenceOr<Schema>>.inferTagOnlyDiscriminatorOrNull(): UnionDiscriminator? {
    if (size < 2) return null

    val caseLiterals = map { subtype ->
        // `null` carries no tag: infer the discriminator from a nullable member's non-null schema.
        val subtypeSchema = subtype.peek().withoutNull().flattenAllOfForUnionDiscriminator()
        val properties = subtypeSchema.properties ?: return null
        val required = subtypeSchema.required.toSet()
        properties.mapNotNull { [propertyName, propertySchema] ->
            val property = propertySchema.peek()
            val literals = property.enumLikeValues().orEmpty().filterNotNull().toSet()
            val isStringLike = property.type == null || property.type == Type.Basic.String
            if (propertyName !in required || literals.isEmpty() || !isStringLike) null
            else propertyName to literals
        }.toMap()
    }

    val commonPropertyNames = caseLiterals
        .map { it.keys }
        .reduce(Set<String>::intersect)

    val discriminators = commonPropertyNames.mapNotNull { propertyName ->
        val values = caseLiterals.map { it[propertyName] }
        if (values.any { it == null } || values.filterNotNull().flatten().distinct().size <= 1) null
        else UnionDiscriminator(propertyName, values.filterNotNull())
    }

    return discriminators.firstOrNull { it.propertyName in PreferredInferredDiscriminatorNames }
        ?: discriminators.singleOrNull()
}

/** The cases of a union; [single] is set instead when all its branches are one case, the type is then that model. */
private class BuiltUnionCases(val cases: List<Model.Union.Case>, val single: Model? = null)

/**
 * One branch of a union as modelled ([subtype]): [context] is the name it was modelled under, [declared] the branch
 * as the document declares it, without the properties next to the union.
 */
private class BuiltCase(
    val index: Int,
    val subtype: ReferenceOr<Schema>,
    val declared: ReferenceOr<Schema>,
    val context: NamingContext,
    val case: Model.Union.Case,
)

context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.buildUnionCases(
    context: SchemaContext,
    subtypes: List<ReferenceOr<Schema>>,
    /** [subtypes] as they are modelled ([withDeclaredNextTo]); the cases are named and tagged by [subtypes]. */
    modelled: List<ReferenceOr<Schema>>,
    discriminator: UnionDiscriminator?,
    dispatch: UnionDispatch,
): BuiltUnionCases {
    val uniqueSubtypes = subtypes.distinct()
    val uniqueModelled = uniqueSubtypes.map { modelled[subtypes.indexOf(it)] }
    val caseDiscriminators = discriminator?.caseValues ?: List(uniqueSubtypes.size) { emptySet() }
    val singleTagCounts = caseDiscriminators
        .mapNotNull { it.singleOrNull() }
        .groupingBy { it }
        .eachCount()
    val unionContexts = uniqueSubtypes.mapIndexed { index, refOrSchema ->
        when {
            dispatch is UnionDispatch.TaggedCustom &&
                    refOrSchema is ReferenceOr.Reference &&
                    refOrSchema.ref != "#" ->
                name.nest(NamingContext.UnionCase(refOrSchema.ref.schemaName()))

            else ->
                caseDiscriminators[index]
                    .singleOrNull()
                    ?.takeIf { tag ->
                        dispatch !is UnionDispatch.Structural &&
                                (dispatch !is UnionDispatch.TaggedCustom || singleTagCounts[tag] == 1)
                    }
                    ?.let { name.nest(NamingContext.UnionCase(it)) }
                    // A `$ref` with the properties next to the union is a class of its own, named after the `$ref`.
                    ?: (refOrSchema as? ReferenceOr.Reference)
                        ?.takeIf { uniqueModelled[index] !== refOrSchema && it.ref != "#" }
                        ?.let { name.nest(NamingContext.UnionCase(it.ref.schemaName())) }
                    ?: name.unionCase(index, refOrSchema, uniqueSubtypes, context)
        }
    }.namedByEnumWhereByPosition(uniqueSubtypes, uniqueModelled, name)

    /**
     * We need to make unionCase NamingContext name generation more powerful:
     *  1. For OpenEnum we want to non-string case to inherit the outer name:
     *      -> "model": { oneOf[{ type: String},{ type: String, enum: [a, b]  }] }
     *      => sealed interface Model should have 2 subtypes CaseString & CaseModel.
     *
     *  2. For similar cases like "open-enum" but with complex types:
     *    -> "event": { oneOf[{ -$ref:EventA }, { -$ref:EventB }, { type: object, properties={} }]
     *    => sealed interface Event with 3 subtypes EventA, EventB, and CaseEvent
     *
     *  So in this case whenever there are n casses, and n-1 cases are references,
     *  then the non-referenced case should inherit the outer name.
     */
    suspend fun buildCase(index: Int, caseContext: NamingContext): Model.Union.Case =
        uniqueModelled[index].resolve(caseContext, context) { scope, resolved ->
            val discriminatorValues = caseDiscriminators[index]
            val model = when (dispatch) {
                is UnionDispatch.NativeDiscriminator -> with(scope) {
                    resolved.toDiscriminatedUnionCaseModel(
                        context = context,
                        caseContext = caseContext,
                        discriminatorField = dispatch.propertyName,
                        caseDiscriminator = discriminatorValues.singleOrNull(),
                    )
                }

                // With a default case (OpenAPI 3.2 `defaultMapping`) a case of one tag has no property for it, as a
                // case of a union of unique tags: its serializer writes the tag. The default keeps the property.
                is UnionDispatch.TaggedCustom if defaultMappingRef() != null && discriminatorValues.size == 1 -> with(scope) {
                    resolved.toDiscriminatedUnionCaseModel(
                        context = context,
                        caseContext = caseContext,
                        discriminatorField = dispatch.propertyName,
                        caseDiscriminator = discriminatorValues.single(),
                    )
                }

                is UnionDispatch.TaggedCustom if defaultMappingRef() != null && discriminatorValues.isEmpty() -> with(scope) {
                    resolved.toDefaultUnionCaseModel(context, caseContext, dispatch.propertyName)
                }

                is UnionDispatch.TaggedCustom -> with(scope) {
                    resolved.toTaggedCustomUnionCaseModel(
                        context = context,
                        caseContext = caseContext,
                    )
                }

                // `null` is the union's own (`hasNullableMember`), decoded before any case is tried: a case is
                // the member's non-null form.
                UnionDispatch.Structural ->
                    scope.registry().engine.transform(scope, scope.registry(), resolved, context, false)
                        .let { if (it.isNullable) it.with(isNullable = false) else it }
            }
            Model.Union.Case(model.asFreeFormObjectBranch(resolved), discriminatorValues)
        }

    val built = uniqueModelled.mapIndexed { index, subtype ->
        BuiltCase(index, subtype, uniqueSubtypes[index], unionContexts[index], buildCase(index, unionContexts[index]))
    }
    return separateCases(built, ::buildCase, context)
}

/**
 * Inline branches that have the properties next to the union and no name of their own (`One`, `Two`) are named after
 * the values of an enum property that tells them apart, when one does: GitHub's check runs are `Completed` and
 * `QueuedOrInProgress`, by the `status` each branch narrows.
 */
context(ctx: Registry.Scope)
private suspend fun List<NamingContext>.namedByEnumWhereByPosition(
    subtypes: List<ReferenceOr<Schema>>,
    modelled: List<ReferenceOr<Schema>>,
    union: NamingContext,
): List<NamingContext> {
    fun nameOf(index: Int): String? = (this[index].nested.lastOrNull() as? NamingContext.UnionCase)?.value
    val inline = indices.filter { subtypes[it] is ReferenceOr.Value<Schema> && modelled[it] !== subtypes[it] }
    val byPosition = inline.filter { nameOf(it) in caseIndex }
    if (inline.size < 2 || byPosition.isEmpty()) return this
    val names = inline.map { subtypes[it].peek() }.enumNames() ?: return this
    val renamed = byPosition.associateWith { names[inline.indexOf(it)] }
    val taken = (indices - byPosition.toSet()).mapNotNull { nameOf(it)?.toPascalCase() }
    if (renamed.values.distinct().size != renamed.size || renamed.values.any { it in taken }) return this
    return mapIndexed { index, context -> renamed[index]?.let { union.nest(NamingContext.UnionCase(it)) } ?: context }
}

/**
 * A branch that is an inline free-form object, `type: object` (in a type array, with `null` at most) without
 * properties and with `additionalProperties` absent or `true`, admits any JSON object but no other value, so its case
 * is a `JsonObject` ([Model.FreeFormJson.isObject]). A branch without `type` admits any value, and a `$ref` keeps the
 * model of its component.
 */
private fun Model.asFreeFormObjectBranch(resolved: ResolvedSchema): Model =
    if (this is Model.FreeFormJson && !isPrimitive && resolved is ResolvedSchema.Value && resolved.schema.isObjectType()) {
        copy(isObject = true)
    } else this

private fun Schema.isObjectType(): Boolean = when (val type = type) {
    Type.Basic.Object -> true
    is Type.Array -> type.types.filterNot { it == Type.Basic.Null }.distinct() == listOf(Type.Basic.Object)
    else -> false
}

/**
 * Two cases of one union must not get one class name, and a decoder must not try one type twice:
 *  - Branches Kotlin cannot tell apart are one case: primitives of one Kotlin type (two `string` branches that differ
 *    by `pattern`, `format`, length or description), and objects with the same properties.
 *  - Different object shapes that would get one name stay separate cases, named by an enum value that tells them
 *    apart (`Succeeded`, `FailedOrRejected`), else by position (`Status1`, `Status2`) with a warning.
 * A union whose cases all have distinct names is returned as it is. Cases of a discriminated union are named by their
 * tag, and are left alone.
 */
context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.separateCases(
    built: List<BuiltCase>,
    buildCase: suspend (Int, NamingContext) -> Model.Union.Case,
    context: SchemaContext,
): BuiltUnionCases {
    val groups = built.filter { it.case.discriminatorValues.isEmpty() }
        .groupBy { it.collisionKey() }
        .filterKeys { it != null }
        .filterValues { it.size > 1 }
    if (groups.isEmpty()) return BuiltUnionCases(built.map { it.case })

    val dropped = mutableSetOf<BuiltCase>()
    val replaced = mutableMapOf<BuiltCase, Model.Union.Case>()
    val renamedGroups = mutableListOf<List<BuiltCase>>()
    for (group in groups.values) {
        val byShape = group.groupBy { it.case.model.wireShape() }.values
        for (sameShape in byShape) {
            dropped += sameShape.drop(1)
            if (sameShape.size > 1) replaced[sameShape.first()] = sameShape.mergedCase()
        }
        if (byShape.size > 1) renamedGroups += byShape.map { it.first() }
    }

    val kept = built.filterNot { it in dropped }
    val renames = mutableMapOf<BuiltCase, Model.Union.Case>()
    for (group in renamedGroups) {
        val taken = (kept - group.toSet()).mapNotNull { it.caseName() }.toMutableSet()
        val base = group.first().caseName().orEmpty()
        val byEnum = group.enumCaseNames()?.takeIf { names -> names.distinct().size == names.size && names.none { it in taken } }
        val names = byEnum ?: group.indices.map { "$base${it + 1}" }.also { numbered ->
            ctx.registry().warn(
                "Union ${name.describe()}: the cases at positions ${group.joinToString(" and ") { "${it.index + 1}" }} " +
                    "are different object shapes that would all be named '$base', and nothing in the schema tells " +
                    "them apart (no `title`, no property with an enum of its own values). " +
                    "They are named ${numbered.joinToString(", ")} by their position."
            )
        }
        group.zip(names).forEach { [case, newName] ->
            if (newName != case.caseName()) {
                renames[case] = buildCase(case.index, name.nest(NamingContext.UnionCase(newName)))
            }
        }
    }

    val cases = kept.map { renames[it] ?: replaced[it] ?: it.case }
    if (cases.size == 1 && built.size > 1 && renamedGroups.isEmpty()) {
        val only = kept.single()
        val model = replaced[only]?.model ?: only.case.model
        // An inline object is modelled again under the name of the union itself, as `oneOf` with one branch does.
        return BuiltUnionCases(cases, if (model is Model.ContextHolder) singleBranch(only.subtype, context) else model)
    }
    return BuiltUnionCases(cases)
}

/** The merged case of [this], cases of one Kotlin type: the first, without the constraints the others do not share. */
private fun List<BuiltCase>.mergedCase(): Model.Union.Case {
    val first = first().case
    val models = map { it.case.model }
    val model = if (models.map { it.constraintShape() }.distinct().size > 1) first.model.withoutConstraints() else first.model
    return first.copy(model = model)
}

private fun BuiltCase.caseName(): String? =
    ((case.model as? Model.ContextHolder)?.context?.takeIf { it == context }?.nested?.lastOrNull() as? NamingContext.UnionCase)
        ?.value?.toPascalCase()?.takeIf { it.isNotBlank() }

/**
 * The name the renderer gives the case: the last `UnionCase` of an inline model's context, else by the Kotlin type of
 * a model without a context. `null` when the case is a reference or named some other way.
 */
private fun BuiltCase.collisionKey(): String? = when (val model = case.model) {
    is Model.Reference -> null
    is Model.ContextHolder -> caseName()?.let { "n:$it" }
    else -> "k:${model.wireShape()}"
}

/**
 * Names for [this], object cases of one name, after the values of a string enum property that tells them apart; the
 * same naming the code gives a string enum case. `null` when no property does.
 */
context(ctx: Registry.Scope)
private suspend fun List<BuiltCase>.enumCaseNames(): List<String>? = map { it.declared.peek() }.enumNames()

/** A name for each of [this] after the values of a string enum property that tells them apart, or `null`. */
context(ctx: Registry.Scope)
private suspend fun List<Schema>.enumNames(): List<String>? {
    val schemas = this
    val candidates = schemas.first().properties?.keys.orEmpty()
    for (property in candidates) {
        val values = schemas.map { schema ->
            schema.properties?.get(property)?.peek()?.enumLikeValues()?.filterNotNull()?.takeIf { it.isNotEmpty() }
        }
        if (values.any { it == null }) continue
        if (values.map { it!!.toSet() }.distinct().size != values.size) continue
        val names = values.map { it!!.joinToString(separator = "Or") { value -> value.toPascalCase() } }
        if (names.all { it.isNotBlank() && it.length < MAX_CODE_LENGTH }) return names
    }
    return null
}

/**
 * What a decoder can tell apart: the shape of the model without its name (context), descriptions, titles and
 * constraints. Referenced types are told apart by name.
 */
private fun Model.wireShape(byName: Boolean = true): String = when (this) {
    is Model.Reference -> "ref(${context})"
    is Model.Primitive.String -> "String"
    is Model.Primitive.Int -> "Int"
    is Model.Primitive.Long -> "Long"
    is Model.Primitive.Float -> "Float"
    is Model.Primitive.Double -> "Double"
    is Model.Primitive.Boolean -> "Boolean"
    is Model.Primitive.Unit -> "Unit"
    is Model.ByteArray, is Model.RawResponse -> "Binary"
    is Model.Date -> "Date"
    is Model.DateTime -> "DateTime"
    is Model.Uuid -> "Uuid"
    is Model.FreeFormJson -> if (isObject) "JsonObject" else "Json"
    is Model.Collection -> "List<${inner.nestedShape(byName)}>"
    // Any JSON object, which a free-form object branch admits too: both are a `JsonObject`, and one case.
    is Model.Dictionary -> if (isAnyJsonObject) "JsonObject" else "Map<${inner.nestedShape(byName)}>"
    is Model.Object -> "Object(${properties.entries.joinToString(",") { [name, property] ->
        "$name${if (property.isRequired) "!" else "?"}${if (property.model.isNullable) "~" else ""}:${property.model.wireShape(byName)}"
    }};${additionalProperties.shape(byName)};${isTransparentWrapper})"
    // The members of an enum of JSON values are told apart by their JSON type too: `"1"` is not `1`.
    is Model.Enum -> "Enum(${inner.wireShape(byName)};${values.joinToString(",") {
        if (isJsonPrimitiveEnum && it is Model.EnumValue.String) "\"${it.value}\"" else it.rawValue.toString()
    }})"
    is Model.Union -> "Union(${dispatch};${cases.joinToString("|") { "${it.discriminatorValues}${it.model.wireShape(byName)}" }})"
    is Model.DiscriminatedObject -> "Discriminated(${context})"
}

/**
 * A collection of inline objects are told apart by name too: they are rendered under the name of their context. Not
 * when comparing one declaration modelled under two names ([byName] `false`).
 */
private fun Model.nestedShape(byName: Boolean): String = when (this) {
    is Model.ContextHolder if byName -> "${this::class.simpleName}(${context})"
    else -> wireShape(byName)
}

private fun Model.Object.AdditionalProperties.shape(byName: Boolean): String = when (this) {
    is Model.Object.AdditionalProperties.Allowed -> value.toString()
    is Model.Object.AdditionalProperties.Schema -> value.wireShape(byName)
}

/** The constraints and defaults of a primitive, which the cases of one Kotlin type may differ in. */
private fun Model.constraintShape(): Any? = when (this) {
    is Model.Primitive.String -> constraint to default
    is Model.Primitive.Int -> constraint to default
    is Model.Primitive.Long -> constraint to default
    is Model.Primitive.Float -> constraint to default
    is Model.Primitive.Double -> constraint to default
    else -> null
}

private fun Model.withoutConstraints(): Model = when (this) {
    is Model.Primitive.String -> copy(constraint = null, default = null)
    is Model.Primitive.Int -> copy(constraint = null, default = null)
    is Model.Primitive.Long -> copy(constraint = null, default = null)
    is Model.Primitive.Float -> copy(constraint = null, default = null)
    is Model.Primitive.Double -> copy(constraint = null, default = null)
    else -> this
}

context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.toDiscriminatedUnionCaseModel(
    context: SchemaContext,
    caseContext: NamingContext,
    discriminatorField: String,
    caseDiscriminator: String?,
): Model {
    val normalizedSchema = schema.normalizedDiscriminatedUnionCase(
        discriminatorField = discriminatorField,
        caseDiscriminator = caseDiscriminator,
    )
    val normalized = when (this) {
        is ResolvedSchema.Reference,
        is ResolvedSchema.Value -> ResolvedSchema.Value(caseContext, normalizedSchema)

        is ResolvedSchema.Recursive -> ResolvedSchema.Recursive(caseContext, normalizedSchema)
    }
    return ctx.registry().engine.transform(ctx, ctx.registry(), normalized, context, true)
}

/**
 * The `$ref` of the default case of this union: OpenAPI 3.2 `discriminator.defaultMapping`, a schema name or a
 * reference, as the values of `mapping`. It is the case of an object whose discriminating property is absent or has
 * a value that selects no other case.
 */
private fun ResolvedSchema.defaultMappingRef(): String? =
    schema.discriminator?.defaultMapping?.let { if (it.startsWith("#")) it else "#/components/schemas/$it" }

private fun ResolvedSchema.isDefaultBranch(branch: ReferenceOr<Schema>): Boolean {
    val default = defaultMappingRef() ?: return false
    return branch is ReferenceOr.Reference && branch.ref.schemaRefNameOrSelf() == default.schemaRefNameOrSelf()
}

/** The branches, and the default case as one more when it is none of them. */
private fun ResolvedSchema.withDefaultBranch(subtypes: List<ReferenceOr<Schema>>): List<ReferenceOr<Schema>> {
    val default = defaultMappingRef() ?: return subtypes
    return if (subtypes.any(::isDefaultBranch)) subtypes else subtypes + ReferenceOr.Reference(default)
}

/**
 * The default case: it has the discriminating property, optional, also when its schema does not declare it or
 * requires it, since an object without the property is this case, and the tag it is read with is written back.
 */
context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.toDefaultUnionCaseModel(
    context: SchemaContext,
    caseContext: NamingContext,
    discriminatorField: String,
): Model {
    val flat = schema.normalizedTaggedCustomUnionCase()
    val property = flat.properties?.get(discriminatorField) ?: ReferenceOr.value(Schema(type = Type.Basic.String))
    val normalized = flat.copy(
        type = flat.type ?: Type.Basic.Object,
        properties = flat.properties.orEmpty() + (discriminatorField to property),
        required = flat.required - discriminatorField,
    )
    val resolved = when (this) {
        is ResolvedSchema.Recursive -> ResolvedSchema.Recursive(caseContext, normalized)
        else -> ResolvedSchema.Value(caseContext, normalized)
    }
    return ctx.registry().engine.transform(ctx, ctx.registry(), resolved, context, true)
}

context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.toTaggedCustomUnionCaseModel(
    context: SchemaContext,
    caseContext: NamingContext,
): Model {
    val normalizedSchema = schema.normalizedTaggedCustomUnionCase()
    val normalized = when (this) {
        is ResolvedSchema.Reference,
        is ResolvedSchema.Value -> ResolvedSchema.Value(caseContext, normalizedSchema)

        is ResolvedSchema.Recursive -> return ctx.registry().engine.transform(ctx, ctx.registry(), this, context, false)
    }
    return ctx.registry().engine.transform(ctx, ctx.registry(), normalized, context, true)
}

context(ctx: Registry.Scope)
private suspend fun Schema.normalizedDiscriminatedUnionCase(
    discriminatorField: String,
    caseDiscriminator: String?,
): Schema =
    withoutNull()
        .flattenAllOfForUnionDiscriminator()
        .stripTagOnlyDiscriminatorProperty(discriminatorField, caseDiscriminator)
        .hoistSingleRemainingObjectProperty()

context(ctx: Registry.Scope)
private suspend fun Schema.normalizedTaggedCustomUnionCase(): Schema =
    withoutNull().flattenAllOfForUnionDiscriminator()

/**
 * The non-null part of a discriminated union member: `null` carries no discriminator, so a member that permits it
 * (`nullable: true`, `type: [T, null]`, or a `null` branch) is the case of its non-null schema, and the union is
 * nullable instead ([io.github.nomisrev.openapi.registry.hasNullableMember]). A member that only
 * wraps a single schema next to its `null`, `oneOf: [{$ref: Cat}, {type: null}]`, is that schema.
 */
context(ctx: Registry.Scope)
internal suspend fun Schema.withoutNull(visited: Set<String> = emptySet()): Schema {
    val type = type
    val nonNullType = if (type is Type.Array) type.types.filter { it != Type.Basic.Null } else null
    val nonNullBranches = listOf(allOf, anyOf, oneOf).map { branches -> branches?.filterNot { it.peek().isNull() } }
    val [nonNullAllOf, nonNullAnyOf, nonNullOneOf] = nonNullBranches
    val permitsNull = nullable == true ||
            (type is Type.Array && nonNullType?.size != type.types.size) ||
            nonNullBranches != listOf(allOf, anyOf, oneOf)
    if (!permitsNull) return this

    val stripped = copy(
        nullable = null,
        type = nonNullType?.let { it.singleOrNull() ?: Type.Array(it) } ?: type,
        allOf = nonNullAllOf,
        anyOf = nonNullAnyOf,
        oneOf = nonNullOneOf,
    )
    val single = nonNullBranches.filterNotNull().singleOrNull()?.singleOrNull()
    val ref = (single as? ReferenceOr.Reference)?.ref
    val onlyWrapsSingle = single != null && ref !in visited &&
            (stripped.type == null || stripped.type == Type.Basic.Object) &&
            stripped.copy(allOf = null, anyOf = null, oneOf = null).isEmpty()
    return if (onlyWrapsSingle) single.peek().withoutNull(visited + listOfNotNull(ref)) else stripped
}

context(ctx: Registry.Scope)
private suspend fun Schema.flattenAllOfForUnionDiscriminator(): Schema =
    allOf
        ?.takeIf { it.isNotEmpty() }
        ?.let { allOfSchemas ->
            (allOfSchemas.map { it.peek().withoutUnionListing(this).flattenAllOfForUnionDiscriminator() } + copy(allOf = null))
                .reduce { acc, schema -> acc.merge(schema) }
        }
        ?: this

context(ctx: Registry.Scope)
private suspend fun Schema.stripTagOnlyDiscriminatorProperty(
    discriminatorField: String,
    caseDiscriminator: String?,
): Schema {
    val currentProperties = properties ?: return this
    val discriminatorProperty = currentProperties[discriminatorField] ?: return this
    if (!discriminatorProperty.isTagOnlyDiscriminator(caseDiscriminator)) return this

    return copy(
        properties = currentProperties - discriminatorField,
        required = required - discriminatorField,
        additionalProperties = additionalProperties ?: AdditionalProperties.Allowed(false),
    )
}

context(ctx: Registry.Scope)
private suspend fun ReferenceOr<Schema>.isTagOnlyDiscriminator(caseDiscriminator: String?): Boolean {
    val propertySchema = peek()
    val explicitValues = propertySchema.discriminatorPropertyTagValues()
    return when {
        explicitValues.singleOrNull() != null ->
            caseDiscriminator == null || explicitValues == setOf(caseDiscriminator)

        caseDiscriminator != null && propertySchema.isPlainStringLikeDiscriminator() -> true
        else -> false
    }
}

context(ctx: Registry.Scope)
private suspend fun Schema.hoistSingleRemainingObjectProperty(): Schema {
    val currentProperties = properties ?: return this
    if (currentProperties.size != 1) return this

    val [propertyName, propertySchema] = currentProperties.entries.single()
    if (required.size != 1 || required.single() != propertyName) return this

    val hoistedSchema = propertySchema.peek()
    if (!hoistedSchema.isHoistableSinglePropertyObject()) return this

    return copy(
        properties = hoistedSchema.properties,
        required = hoistedSchema.required,
        additionalProperties = hoistedSchema.additionalProperties,
    )
}

private fun Schema.isHoistableSinglePropertyObject(): Boolean =
    type == Type.Basic.Object &&
            properties?.isNotEmpty() == true &&
            items == null &&
            oneOf.isNullOrEmpty() &&
            anyOf.isNullOrEmpty() &&
            allOf.isNullOrEmpty() &&
            enumLikeValues().isNullOrEmpty() &&
            when (val value = additionalProperties) {
                null -> true
                is AdditionalProperties.Allowed -> !value.value
                is AdditionalProperties.PSchema -> false
            }

@Suppress("CyclomaticComplexMethod", "UnsafeCallOnNullableType")
context(ctx: Registry.Scope)
suspend fun NamingContext.unionCase(
    index: Int,
    subtype: ReferenceOr<Schema>,
    allSubtypes: List<ReferenceOr<Schema>>,
    context: SchemaContext
): NamingContext {
    val schema = subtype.peek()

    if (schema.type == Type.Basic.Array && schema.items != null) {
        return when (val refOrSchema = schema.items!!) {
            is ReferenceOr.Reference -> NamingContext.reference(refOrSchema.ref.schemaName(), context)
            is ReferenceOr.Value<Schema> ->
                if (refOrSchema.value.isComplexCompositeUnionCase()) {
                    nest(NamingContext.UnionCase(refOrSchema.value.unionCaseName(index)))
                } else {
                    unionCase(index, refOrSchema, allSubtypes, context)
                }
        }
    }

    val discriminatorValue: String? = schema.discriminator?.mapping?.let { discriminator ->
        when (subtype) {
            is ReferenceOr.Reference -> discriminator[subtype.ref.schemaName()]
            is ReferenceOr.Value<Schema> -> null
        }
    }

    val specialName = schema.properties
        ?.entries
        ?.firstOrNull { [key, _] -> key in setOf("type", "event", $$"$type") }
        ?.let { [_, refOrSchema] -> refOrSchema.peek().enumLikeValues()?.singleOrNull() }

    // A `null` member is no enum constant (it makes the enum nullable), so it is no part of the name.
    @Suppress("MagicNumber")
    val enumName =
        schema.enumLikeValues()?.filterNotNull()?.joinToString(prefix = "", separator = "Or") {
            it.replaceFirstChar(Char::uppercaseChar)
        }?.takeIf { it.isNotEmpty() && it.length < 90 }

    /**
     * Checks if this is an OpenEnum pattern where n-1 cases are plain string types
     * and 1 case is a string enum. Returns true if current subtype is the enum case.
     */
    suspend fun isOpenEnumCase(): Boolean {
        if (allSubtypes.size < 2) return false
        val schemas = allSubtypes.map { it.peek() }
        val stringTypes = schemas.filter { it.type == Type.Basic.String && it.enumLikeValues() == null }
        val enumTypes = schemas.filter { it.type == Type.Basic.String && it.enumLikeValues() != null }
        return stringTypes.size == allSubtypes.size - 1 &&
                enumTypes.size == 1 &&
                schema.type == Type.Basic.String &&
                schema.enumLikeValues() != null
    }

    /**
     * Checks if this is a reference pattern where n-1 cases are references
     * and 1 case is a non-reference (value). Returns true if current subtype is the non-reference case.
     */
    fun isNonReferenceCaseInRefPattern(): Boolean {
        val referenceCount = allSubtypes.count { it is ReferenceOr.Reference }
        val valueCount = allSubtypes.count { it is ReferenceOr.Value }
        return referenceCount == allSubtypes.size - 1 &&
                valueCount == 1 &&
                subtype is ReferenceOr.Value &&
                schema.type == Type.Basic.Object
    }

    /**
     * Checks if this is a reference pattern where n-1 cases are references
     * and 1 case is a non-reference (value). Returns true if current subtype is the non-reference case.
     */
    suspend fun isObjectInPrimitivePattern(): Boolean {
        val referenceCount = allSubtypes.count { it.peek().type in primitives }
        val valueCount = allSubtypes.count { it is ReferenceOr.Value }
        return referenceCount == allSubtypes.size - 1 &&
                valueCount == 1 &&
                subtype is ReferenceOr.Value
    }

    val name = when {
        allSubtypes.size == 1 -> "Case"
        discriminatorValue != null -> discriminatorValue
        specialName != null -> specialName
        isOpenEnumCase() -> enumName ?: "CaseEnum"
        isNonReferenceCaseInRefPattern() -> "CaseElse"
        else -> schema.unionCaseName(index)
    }

    return nest(NamingContext.UnionCase(name))
}

private val primitives = setOf(Type.Basic.String, Type.Basic.Number, Type.Basic.Boolean, Type.Basic.Integer)

private const val MAX_CODE_LENGTH = 90

/**
 * Generates a union case name based on the schema type and structure.
 * For objects: joins property names with "And" (e.g., `AgeAndName`)
 * For primitives: uses type-based names (e.g., `CaseInt`, `CaseString`)
 * For enums: joins enum values with "Or" (e.g., `AscOrDesc`)
 */
@Suppress(
    "CyclomaticComplexMethod",
    "CastNullableToNonNullableType",
    "ReturnCount"
)
private fun Schema.unionCaseName(index: Int): String {
// TODO: this seems not correct here
    title?.toPascalCase()?.takeIf { it.isNotBlank() }?.let { return it }
    compositeUnionCaseName(index)?.let { return it }
    return when (type) {
        Type.Basic.Object -> specialUnionCaseName() ?: objectUnionCaseName(index)

        Type.Basic.Number -> if (format == "float") "CaseFloat" else "CaseDouble"
        Type.Basic.Boolean -> "CaseBoolean"
        // An enum of integers is named after its values, as one of strings is (`AOrB`): `Value98Or99`.
        Type.Basic.Integer -> enumLikeValues()?.filterNotNull()
            ?.takeIf { values -> values.isNotEmpty() && values.all { value -> value.all(Char::isDigit) } }
            ?.joinToString(separator = "Or", prefix = "Value")?.takeIf { it.length < MAX_CODE_LENGTH }
            ?: if (format == "int32") "CaseInt" else "CaseLong"

        Type.Basic.String -> when {
            enumLikeValues() != null -> enumLikeValues()?.filterNotNull()?.joinToString(separator = "Or") {
                it.toPascalCase()
            }?.takeIf { it.isNotEmpty() && it.length < MAX_CODE_LENGTH } ?: caseIndex.getOrElse(index) { "Case$index" }

            format == "binary" -> "CaseBinary"
            format == "uuid" -> "CaseUuid"
            format == "date" -> "CaseDate"
            format == "date-time" -> "CaseDateTime"
            else -> format?.takeIf { it.isNotBlank() }?.let { "Case${it.toPascalCase()}" } ?: "CaseString"
        }

        Type.Basic.Array -> "CaseArray"
        Type.Basic.Null -> "CaseNull"

        is Type.Array -> (type as Type.Array).types.joinToString(
            prefix = "Case",
            separator = "Or"
        ) { it.name.toPascalCase() }.takeIf { it.length < MAX_CODE_LENGTH }
            ?: caseIndex.getOrElse(index) { "Case$index" }

        null -> caseIndex.getOrElse(index) { "Case$index" }
    }
}

private fun Schema.compositeUnionCaseName(index: Int): String? {
    val branches = oneOf.orEmpty().ifEmpty { anyOf.orEmpty() }.ifEmpty { allOf.orEmpty() }
    if (branches.size < 2) return null

    val names = branches.mapIndexedNotNull { branchIndex, refOrSchema ->
        val schema = refOrSchema.valueOrNull() ?: return@mapIndexedNotNull when (refOrSchema) {
            is ReferenceOr.Reference -> refOrSchema.ref.schemaName().toPascalCase().takeIf { it.isNotBlank() }
            is ReferenceOr.Value -> null
        }

        schema.unionCaseName(branchIndex).removePrefix("Case").takeIf { it.isNotBlank() }
    }

    // The members of an `allOf` all hold: `AAndX`. The branches of a union are alternatives: `AOrX`.
    val separator = if (oneOf.isNullOrEmpty() && anyOf.isNullOrEmpty()) "And" else "Or"
    return names.distinct()
        .takeIf { it.size >= 2 }
        ?.joinToString(separator = separator)
        ?.takeIf { it.length < MAX_CODE_LENGTH }
        ?: caseIndex.getOrElse(index) { "Case$index" }
}

private fun Schema.specialUnionCaseName(): String? =
    properties
        ?.entries
        ?.firstOrNull { [key, _] -> key in setOf("type", "event", "\$type") }
        ?.let { [_, refOrSchema] -> refOrSchema.valueOrNull()?.enumLikeValues()?.singleOrNull()?.toPascalCase() }
        ?.takeIf { it.isNotBlank() }

private fun Schema.objectUnionCaseName(index: Int): String {
    val props = properties?.entries.orEmpty()
    if (props.size == 1) {
        val [name, refOrSchema] = props.single()
        val suffix = refOrSchema.valueOrNull()?.objectUnionPropertySuffix()
        if (!suffix.isNullOrBlank()) {
            return "${name.toPascalCase()}$suffix"
        }
    }
    return props.joinToString(prefix = "", separator = "And") { [name, _] -> name.toPascalCase() }
        .takeIf { it.isNotBlank() && it.length < MAX_CODE_LENGTH }
        ?: caseIndex.getOrElse(index) { "Case$index" }
}

private fun Schema.objectUnionPropertySuffix(): String? = when (type) {
    Type.Basic.Array -> items?.valueOrNull()?.collectionEntrySuffix()
    Type.Basic.Object,
    Type.Basic.Number,
    Type.Basic.Boolean,
    Type.Basic.Integer,
    Type.Basic.Null,
    Type.Basic.String,
    is Type.Array,
    null -> null
}

private fun Schema.collectionEntrySuffix(): String? = when (type) {
    Type.Basic.String -> "Strings"
    Type.Basic.Integer -> if (format == "int32") "Ints" else "Longs"
    Type.Basic.Number -> if (format == "float") "Floats" else "Doubles"
    Type.Basic.Boolean -> "Booleans"
    Type.Basic.Object ->
        properties?.keys
            ?.joinToString(separator = "And") { it.toPascalCase() }
            ?.takeIf(String::isNotBlank)
            ?.pluralizeCaseName()

    Type.Basic.Array -> items?.valueOrNull()?.collectionEntrySuffix()?.removeSuffix("s")?.plus("List")
    Type.Basic.Null,
    is Type.Array,
    null -> null
}

private fun String.pluralizeCaseName(): String =
    when {
        endsWith("s") -> this
        endsWith("y") && length > 1 && this[length - 2].lowercaseChar() !in setOf('a', 'e', 'i', 'o', 'u') ->
            dropLast(1) + "ies"

        else -> this + "s"
    }

private fun Schema.isComplexCompositeUnionCase(): Boolean =
    type == null &&
            enumLikeValues() == null &&
            (
                    oneOf.orEmpty().isNotEmpty() ||
                            anyOf.orEmpty().isNotEmpty() ||
                            allOf.orEmpty().isNotEmpty()
                    )

val caseIndex = listOf(
    "One",
    "Two",
    "Three",
    "Four",
    "Five",
    "Six",
    "Seven",
    "Eight",
    "Nine",
    "Ten",
    "Eleven",
    "Twelve",
    "Thirteen",
    "Fourteen",
    "Fifteen",
    "Sixteen",
)

private const val SCHEMA_REF_PREFIX = "#/components/schemas/"

private fun String.schemaRefNameOrSelf(): String =
    if (startsWith(SCHEMA_REF_PREFIX)) schemaName() else this

context(ctx: Registry.Scope)
@Suppress("ReturnCount")
private suspend fun Schema.Discriminator?.discriminatorValueForSubtype(
    subtype: ReferenceOr<Schema>,
    fallbackToSubtypeName: Boolean = true,
    visitedRefs: Set<String> = emptySet(),
): Set<String> {
    if (this == null) return emptySet()

    val mapped = when (subtype) {
        is ReferenceOr.Reference -> {
            val subtypeRefName = subtype.ref.schemaRefNameOrSelf()
            mapping
                ?.entries
                ?.filter { [_, ref] ->
                    ref == subtype.ref || ref.schemaRefNameOrSelf() == subtypeRefName
                }
                ?.mapTo(linkedSetOf()) { [key, _] -> key }
        }

        is ReferenceOr.Value<Schema> -> null
    }
    if (!mapped.isNullOrEmpty()) return mapped

    val discriminatorValues = subtype.discriminatorTagsForProperty(propertyName, visitedRefs)
    if (discriminatorValues.isNotEmpty()) return discriminatorValues

    if (!fallbackToSubtypeName) return emptySet()

    return when (subtype) {
        is ReferenceOr.Reference -> subtype.ref.schemaRefNameOrSelf().takeUnless { it == "#" }?.let(::setOf).orEmpty()
        is ReferenceOr.Value<Schema> -> emptySet()
    }
}

context(ctx: Registry.Scope)
private suspend fun ReferenceOr<Schema>.discriminatorTagsForProperty(
    propertyName: String,
    visitedRefs: Set<String> = emptySet(),
): Set<String> = when (this) {
    is ReferenceOr.Reference ->
        if (ref in visitedRefs) emptySet()
        else peek().discriminatorTagsForProperty(propertyName, visitedRefs + ref)

    is ReferenceOr.Value<Schema> -> value.discriminatorTagsForProperty(propertyName, visitedRefs)
}

context(ctx: Registry.Scope)
private suspend fun Schema.discriminatorTagsForProperty(
    propertyName: String,
    visitedRefs: Set<String> = emptySet(),
): Set<String> {
    val flattened = flattenAllOfForUnionDiscriminator()
    val directTags = flattened.properties
        ?.get(propertyName)
        ?.discriminatorPropertyTagValues(visitedRefs)
        .orEmpty()
    if (directTags.isNotEmpty()) return directTags

    val branches = flattened.oneOf.orEmpty().ifEmpty { flattened.anyOf.orEmpty() }
    val nestedDiscriminator = flattened.discriminator
    if (branches.isNotEmpty() && nestedDiscriminator?.propertyName == propertyName) {
        val nestedTags = branches.flatMapTo(linkedSetOf()) { branch ->
            nestedDiscriminator.discriminatorValueForSubtype(
                branch,
                fallbackToSubtypeName = false,
                visitedRefs = visitedRefs,
            )
        }
        if (nestedTags.isNotEmpty()) return nestedTags
    }

    return emptySet()
}

context(ctx: Registry.Scope)
private suspend fun ReferenceOr<Schema>.discriminatorPropertyTagValues(
    visitedRefs: Set<String> = emptySet(),
): Set<String> = when (this) {
    is ReferenceOr.Reference ->
        if (ref in visitedRefs) emptySet()
        else peek().discriminatorPropertyTagValues(visitedRefs + ref)

    is ReferenceOr.Value<Schema> -> value.discriminatorPropertyTagValues(visitedRefs)
}

context(ctx: Registry.Scope)
private suspend fun Schema.discriminatorPropertyTagValues(
    visitedRefs: Set<String> = emptySet(),
): Set<String> {
    val flattened = flattenAllOfForUnionDiscriminator()
    val direct = flattened.enumLikeValues()
        .orEmpty()
        .filterNotNull()
        .toCollection(linkedSetOf())
    if (direct.isNotEmpty()) return direct

    val branches = flattened.oneOf.orEmpty().ifEmpty { flattened.anyOf.orEmpty() }
    if (branches.isEmpty()) return emptySet()

    return branches.flatMapTo(linkedSetOf()) { branch ->
        branch.discriminatorPropertyTagValues(visitedRefs)
    }
}

context(ctx: Registry.Scope)
private suspend fun ReferenceOr<Schema>.isPlainStringLikeDiscriminator(
    visitedRefs: Set<String> = emptySet(),
): Boolean = when (this) {
    is ReferenceOr.Reference ->
        ref !in visitedRefs && peek().isPlainStringLikeDiscriminator(visitedRefs + ref)

    is ReferenceOr.Value<Schema> -> value.isPlainStringLikeDiscriminator(visitedRefs)
}

context(ctx: Registry.Scope)
private suspend fun Schema.isPlainStringLikeDiscriminator(
    visitedRefs: Set<String> = emptySet(),
): Boolean {
    val flattened = flattenAllOfForUnionDiscriminator()
    if (flattened.enumLikeValues() != null) return false
    if (flattened.type == Type.Basic.String) return true

    val branches = flattened.oneOf.orEmpty().ifEmpty { flattened.anyOf.orEmpty() }
    if (branches.isEmpty()) return false

    val nonNullBranches = branches.filterNot { it.peek().isNull() }
    return nonNullBranches.size == 1 && nonNullBranches.single().isPlainStringLikeDiscriminator(visitedRefs)
}
