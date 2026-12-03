@file:Suppress("TooManyFunctions")
package io.github.nomisrev.openapi.transformers

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.merge
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.routes.notNullable
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.pipeline.plugins.composite.requireNoAliasCycle
import io.github.nomisrev.openapi.pipeline.plugins.composite.singleBranch
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.ResolvedSchema
import io.github.nomisrev.openapi.registry.description
import io.github.nomisrev.openapi.registry.isObjectWithDiscriminator
import io.github.nomisrev.openapi.registry.peek
import io.github.nomisrev.openapi.registry.resolve
import io.github.nomisrev.openapi.registry.schemaName
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.pipeline.plugins.composite.AllOfNullableFlattenPlugin
import kotlinx.serialization.json.JsonElement

/**
 * Models this schema's `allOf` of [allOf], its members (without the `null` ones [AllOfNullableFlattenPlugin] takes
 * out), and of the keywords next to `allOf` that say what a value looks like ([valueShape]): see [resolveAllOf].
 */
context(scope: Registry.Scope)
suspend fun ResolvedSchema.allOf(context: SchemaContext, allOf: List<ReferenceOr<Schema>>): Model {
    val model = if (this is ResolvedSchema.Reference) {
        schema.discriminatedSubtypeOrNull(context, reference.name)?.let { naming ->
            Model.Reference(naming, description(), isNullable, schema.title)
        } ?: resolveAllOf(allOf, context)
    } else {
        resolveAllOf(allOf, context)
    }
    // The `type` next to `allOf` applies to the same value: one that does not name `null` rejects it for the members.
    return if (schema.typeRejectsNull() && model.isNullable) model.notNullable() else model
}

/**
 * Whether this schema's own `type` rejects `null`: it has one, that is not and does not list `"null"`, without
 * `nullable: true` next to it. Next to `allOf` it decides, whatever the members accept.
 */
internal fun Schema.typeRejectsNull(): Boolean = when (val type = type) {
    null -> false
    is Schema.Type.Basic -> type != Schema.Type.Basic.Null
    is Schema.Type.Array -> Schema.Type.Basic.Null !in type.types
} && nullable != true

/**
 * The keywords of a schema all apply, `allOf` being one of them: the keywords next to `allOf` that say what a value
 * looks like (`properties`, `required`, `additionalProperties`, `items`, `enum`: [valueShape]) are one more member,
 * merged after [allOf] ([mergeDeclaredNextTo]). `User: {allOf: [{$ref: DirectoryObject}], properties: {...}}` has the
 * properties of both. Annotations next to `allOf` (`description`, `nullable`, `default`, `readOnly`, ...) change
 * nothing in how it resolves, and neither do keywords that only restate the `$ref` (a `required` of properties its
 * target already requires).
 *
 * A named component `allOf: [{$ref: X}]` is an alias of X with its own name, like `anyOf`/`oneOf: [{$ref: X}]`:
 * X's schema modelled under the component's name, see [singleBranch]. A named component with several members, or
 * with keywords next to its single `$ref`, is the merged schema modelled under the component's name, as if the
 * component declared the merged keywords itself: `{allOf: [{type: array, items: X}, {minItems: 1}]}` is
 * `{type: array, items: X, minItems: 1}`. Either way the component's own `description` and `title` win over its
 * members'. Merging as an inline value instead models a primitive, collection or map as its bare value, so the
 * component, which `$ref`s to it still name, is never generated while array items, map values and bodies silently
 * use the bare value.
 *
 * An inline `allOf` whose other members and keywords next to it only annotate or restate its `$ref` is that `$ref`
 * ([restatedRefOrNull]); otherwise it is the merged schema, an inline type.
 */
context(scope: Registry.Scope)
private suspend fun ResolvedSchema.resolveAllOf(
    allOf: List<ReferenceOr<Schema>>,
    context: SchemaContext
): Model {
    val merged = schema.declaredNextToAllOf()
        ?.takeUnless { own -> restatesRef(allOf, own) }
        ?.let { own ->
            val members = mergeMembers(allOf)
            members.withoutRestatedType(own, name.describe()).takeUnless { it == Schema() }
                // Null when the keywords next to `allOf` cannot be merged: they are ignored, with a warning.
                ?.let { declared -> members.mergeDeclaredNextTo(declared, name.describe()) }
        }
    if (merged != null) return resolveMerged(merged, context)
    return when (val single = allOf.singleOrNull()) {
        is ReferenceOr.Reference if this is ResolvedSchema.Reference -> {
            requireNoAliasCycle(single, throughAllOf = true)
            // A base that lists this component as a branch is, for the component, its other keywords.
            resolveMerged(single.peek().withoutUnionListing(schema), context)
        }
        else -> {
            val restated = if (this is ResolvedSchema.Reference) null else allOf.restatedRefOrNull()
            if (restated != null) {
                // `allOf: [{$ref: X}, {description: ...}]` is X with an annotation: resolved as the `$ref`, so a way
                // back to a schema being expanded is a reference to it, and X is not generated again where it is used.
                restated.withDefault(schema.default).toModel(name, context)
            } else {
                resolveMerged(mergeMembers(allOf), context)
            }
        }
    }
}

/**
 * Whether [own], the keywords next to [allOf], only restate its `$ref` so that it stays what it is without them: for a
 * named component the alias of its single `$ref`, for an inline schema the `$ref` ([restatedRefOrNull]).
 */
context(scope: Registry.Scope)
private suspend fun ResolvedSchema.restatesRef(allOf: List<ReferenceOr<Schema>>, own: Schema): Boolean =
    if (this is ResolvedSchema.Reference) {
        (allOf.singleOrNull() as? ReferenceOr.Reference)?.let { own.onlyRestates(it.peek()) } == true
    } else {
        (allOf + ReferenceOr.value(own)).restatedRefOrNull() != null
    }

context(scope: Registry.Scope)
private suspend fun ResolvedSchema.mergeMembers(allOf: List<ReferenceOr<Schema>>): Schema =
    try {
        with(scope) { allOf.map { it.peek().withoutUnionListing(schema) }.reduce { acc, or -> acc.merge(or) } }
    } catch (e: IllegalArgumentException) {
        throw IllegalArgumentException("allOf members of '${name.describe()}' are incompatible: ${e.message}", e)
    }

/** Models [merged], the merge of this schema's `allOf`, as this named component or as the inline type it is. */
context(scope: Registry.Scope)
private suspend fun ResolvedSchema.resolveMerged(merged: Schema, context: SchemaContext): Model {
    val registry = scope.registry()
    // The schema documents itself: its own `default`, description and title, not those of the schemas it extends.
    val merged = merged.copy(
        default = schema.default ?: merged.default,
        description = schema.description ?: merged.description,
        title = schema.title ?: merged.title,
    )
    return when (val resolved = this@resolveMerged) {
        is ResolvedSchema.Reference ->
            registry.engine.transform(scope, registry, ResolvedSchema.Reference(resolved.reference, merged), context, true)

        else -> {
            // The merged object is the type the inline `allOf` is: where its members lead back to this same
            // `allOf`, it is that type, which is a reference to the object named here.
            val inner = if (merged.properties != null) scope.expandingMerge(schema, name) else scope
            with(inner) {
                ReferenceOr.value(merged).resolve(name, context) { s, r ->
                    registry.engine.transform(s, registry, r, context, true)
                }
            }
        }
    }
}

/** This reference with [default], the `default` next to the `allOf` it is the only member of, next to it. */
private fun ReferenceOr.Reference.withDefault(default: JsonElement?): ReferenceOr.Reference =
    if (default == null) this else copy(siblings = (siblings ?: Schema()).copy(default = default))

/** The schema this naming context names, such as `Pet` or `Pet.owner`, for error messages. */
internal fun NamingContext.describe(): String {
    val head = when (val head = head) {
        is NamingContext.Reference -> head.name
        is NamingContext.Path -> "${head.method.value} /${head.segments.joinToString("/") { it.declared }}"
    }
    return (listOf(head) + nested.map { nested ->
        when (nested) {
            is NamingContext.ObjectProperty -> nested.name
            else -> nested.toString()
        }
    }).joinToString(".")
}

context(scope: Registry.Scope)
private tailrec suspend fun ReferenceOr<Schema>.getSuperTypeOrNull(
    context: SchemaContext,
    name: String,
): NamingContext? {
    val parentSchema = peek()
    val superTypeOrNull = parentSchema
        .allOf
        ?.singleOrNull { it.isObjectWithDiscriminator() }
    return if (superTypeOrNull != null) {
        superTypeOrNull.getSuperTypeOrNull(context, name)
    } else {
        if (parentSchema.discriminator?.mapping?.contains(name) == true) {
            parentSchema.discriminator
                ?.mapping
                ?.entries
                ?.singleOrNull { [_, ref] ->
                    ref.schemaName() == name
                }?.let { [mappingName, _] ->
                    NamingContext.reference((this as ReferenceOr.Reference).ref.schemaName(), context)
                        .nest(NamingContext.DiscriminatedObjectCase(mappingName))
                }
        } else null
    }
}
