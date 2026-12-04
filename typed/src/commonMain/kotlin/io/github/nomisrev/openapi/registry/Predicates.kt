package io.github.nomisrev.openapi.registry

import io.github.nomisrev.openapi.transformers.typeRejectsNull
import io.github.nomisrev.openapi.NamingContext.Companion.reference
import io.github.nomisrev.openapi.enumLikeValues
import io.github.nomisrev.openapi.hasNullEnumMember
import io.github.nomisrev.openapi.isOnlyNullEnum
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.ReferenceOr.Companion.schema
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.pipeline.plugins.composite.compositeTakesPrecedence
import io.github.nomisrev.openapi.registry.ResolvedSchema.Reference
import io.github.nomisrev.openapi.registry.ResolvedSchema.Value
import io.github.nomisrev.openapi.transformers.hasSubtypes
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract

context(ctx: Registry.Scope)
suspend fun ReferenceOr<Schema>.readOnly(): Boolean? = accessAnnotation(true, emptySet())

context(ctx: Registry.Scope)
suspend fun ReferenceOr<Schema>.writeOnly(): Boolean? = accessAnnotation(false, emptySet())

context(ctx: Registry.Scope)
private suspend fun ReferenceOr<Schema>.accessAnnotation(read: Boolean, visited: Set<String>): Boolean? {
    if (this is ReferenceOr.Reference) {
        (if (read) readOnly else writeOnly)?.let { return it }
        if (ref == "#" || ref in visited) return null
    }
    val schema = peek()
    val own = if (read) schema.readOnly else schema.writeOnly
    val next = if (this is ReferenceOr.Reference) visited + ref else visited
    return if (schema.allOf.orEmpty().any { it.accessAnnotation(read, next) == true }) true else own
}

context(ctx: Registry.Scope)
suspend fun ResolvedSchema.isOpenEnumeration(): Boolean = with(ctx) {
    val anyOf = schema.anyOf ?: return false
    if (anyOf.size != 2) return false
    val enum = anyOf.singleOrNull { it.peek().enumLikeValues() != null } ?: return false
    val other = (anyOf - enum).singleOrNull() ?: return false
    // TODO: what about other open enums? Should we detect type of enum at parse time?
    other.peek().type == Schema.Type.Basic.String
}

context(ctx: Registry.Scope)
suspend fun ResolvedSchema.isAnyOfNullableType(): Boolean = with(ctx) {
    val anyOf = schema.anyOf ?: return false
    return anyOf.any { it.peek().isNull() }
}

private val nullableSchema = Schema(nullable = true)

/**
 * Whether this schema admits only `null`: `type: null`, a bare `nullable: true`, or an enum whose only member is `null`
 * (`{"enum": [null]}`, drf-spectacular's `NullEnum`). As a branch of a composite it is a `null` branch: the composite is
 * nullable and has no case for it.
 */
fun Schema.isNull(): Boolean =
    type == Schema.Type.Basic.Null || this == nullableSchema || isOnlyNullEnum()

context(ctx: Registry.Scope)
suspend fun ResolvedSchema.isOneOfNullableType(): Boolean = with(ctx) {
    val oneOf = schema.oneOf ?: return false
    oneOf.any { it.peek().isNull() }
}

context(ctx: Registry.Scope)
suspend fun ResolvedSchema.isAllOfNullableType(): Boolean = with(ctx) {
    val allOf = schema.allOf ?: return false
    allOf.any { it.peek().isNull() }
}

/**
 * Whether this schema's model is nullable: `nullable: true`, a `type` array listing `"null"`, an `enum` with a `null`
 * member, an `anyOf`/`oneOf`/`allOf` with a `null` branch, which the composite nullable-flatten plugins model
 * as a nullable `X?`, or a single-`$ref` alias `anyOf`/`oneOf`/`allOf: [{$ref: X}]` of a nullable X, which models
 * X's (nullable) schema, or an `anyOf`/`oneOf` with a member that permits `null` ([hasNullableMember]), or an
 * `allOf` of members that all permit `null` ([allOfNullability]), which the merged model is. A `$ref` that is not resolved (a property, a recursive reference) must use this so
 * the use site is nullable exactly when the referenced model is.
 */
context(ctx: Registry.Scope)
suspend fun ResolvedSchema.isNullableModel(): Boolean = schema.isNullableModel(emptySet())

context(ctx: Registry.Scope)
private suspend fun Schema.isNullableModel(visited: Set<String>): Boolean {
    val type = type
    if (nullable == true || (type is Schema.Type.Array && Schema.Type.Basic.Null in type.types)) return true
    if (hasNullEnumMember()) return true
    // A `type` next to `allOf` that does not name `null` rejects it, whatever the members accept.
    if (!allOf.isNullOrEmpty() && typeRejectsNull()) return false
    if (!compositeTakesPrecedence()) return false
    val composites = listOfNotNull(allOf, anyOf, oneOf)
    if (composites.flatten().any { it.peek().isNull() }) return true
    if (listOfNotNull(anyOf, oneOf).flatten().hasNullableMember(visited)) return true
    val target = composites.singleOrNull()?.singleOrNull()
    if (target is ReferenceOr.Reference) return target.ref !in visited && target.peek().isNullableModel(visited + target.ref)
    val allOf = allOf
    return composites.size == 1 && !allOf.isNullOrEmpty() && allOf.allOfNullability(visited) == AllOfNullability.Permits
}

/** How a schema, as one of the schemas an `allOf` merges, constrains `null`. */
internal enum class AllOfNullability {
    /** It permits `null` itself: its model is nullable ([isNullableModel]). */
    Permits,

    /** It only annotates or constrains other types (`description`, `maxLength`, ...), which `null` satisfies. */
    Neutral,

    /** It excludes `null`. */
    Excludes
}

/**
 * Whether merging these schemas as `allOf` members permits `null`. An instance validates against `allOf` only when it
 * validates against every member, so the merge permits `null` only when no member excludes it. Members that only
 * annotate do not decide it: at least one member must permit `null` itself, so a `description` member next to a
 * nullable `$ref` stays nullable, and an `allOf` of only annotating members is not made nullable.
 */
context(ctx: Registry.Scope)
internal suspend fun List<ReferenceOr<Schema>>.allOfNullability(visited: Set<String> = emptySet()): AllOfNullability =
    map { member ->
        when (member) {
            is ReferenceOr.Reference ->
                if (member.ref in visited) AllOfNullability.Excludes
                else member.peek().allOfNullability(visited + member.ref)

            is ReferenceOr.Value<Schema> -> member.value.allOfNullability(visited)
        }
    }.combine()

internal fun List<AllOfNullability>.combine(): AllOfNullability = when {
    AllOfNullability.Excludes in this -> AllOfNullability.Excludes
    AllOfNullability.Permits in this -> AllOfNullability.Permits
    else -> AllOfNullability.Neutral
}

context(ctx: Registry.Scope)
internal suspend fun Schema.allOfNullability(visited: Set<String> = emptySet()): AllOfNullability = when {
    isNullableModel(visited) -> AllOfNullability.Permits
    isNonStructural() -> AllOfNullability.Neutral
    else -> AllOfNullability.Excludes
}

/** A schema without any keyword that shapes a value: it only annotates, or constrains values of other types. */
internal fun Schema.isNonStructural(): Boolean =
    type == null &&
            properties == null &&
            additionalProperties == null &&
            items == null &&
            allOf.isNullOrEmpty() &&
            oneOf.isNullOrEmpty() &&
            anyOf.isNullOrEmpty() &&
            enumLikeValues() == null

/**
 * Whether one of these `anyOf`/`oneOf` members permits `null`, such as a `$ref` to `anyOf: [string, null]`, an inline
 * `nullable: true` or `type: [string, null]` member, or a `$ref` to `oneOf: [{$ref: Cat}, {type: null}]`. `null`
 * validates against that member, so it validates against the union: the union itself is nullable, and the member is
 * modelled as its non-null case. JSON `null` is decoded as the union's own `null` before any case is tried, so a case
 * could never hold it, and with a discriminator (explicit or inferred) `null` carries no tag to select a case anyway.
 * A `oneOf` with several members that permit `null` is strictly ambiguous for `null` (it matches more than one), but
 * it is nullable too: `null` is still the only reading of it, and cases are not checked for exclusivity for any other
 * value either.
 */
context(ctx: Registry.Scope)
suspend fun List<ReferenceOr<Schema>>.hasNullableMember(): Boolean = hasNullableMember(emptySet())

context(ctx: Registry.Scope)
private suspend fun List<ReferenceOr<Schema>>.hasNullableMember(visited: Set<String>): Boolean =
    any { member ->
        when (member) {
            is ReferenceOr.Reference ->
                member.ref !in visited && member.peek().isNullableModel(visited + member.ref)

            is ReferenceOr.Value<Schema> -> member.value.isNullableModel(visited)
        }
    }

context(ctx: Registry.Scope)
suspend fun ResolvedSchema.Reference.isObjectWithDiscriminator(): Boolean =
    schema.isObjectWithDiscriminator(reference.name)

@OptIn(ExperimentalContracts::class)
context(ctx: Registry.Scope)
suspend fun ReferenceOr<Schema>.isObjectWithDiscriminator(): Boolean {
    contract {
        returns(true) implies (this@isObjectWithDiscriminator is ReferenceOr.Reference)
    }
    return when (this) {
        // Only a component is the base of a hierarchy: a JSON Pointer to a schema inside one has no name.
        is ReferenceOr.Reference if ctx.registry().componentSchemaNameOrNull(ref) != null &&
            peek().isObjectWithDiscriminator(ref.schemaName()) -> true
        is ReferenceOr.Reference, is ReferenceOr.Value<*> -> false
    }
}

/**
 * Whether this schema, the component [ref], is the base of a discriminated hierarchy ([toDiscriminatedObject]): it has
 * `properties` and a discriminator, and either a mapping whose schemas are the base or extend something through
 * `allOf`, or no mapping (the implicit mapping, whose tags are schema names), no `oneOf`/`anyOf` that would select the
 * value instead, and at least one component that extends it ([hasSubtypes]). A base without a mapping or subtypes is a
 * plain object.
 */
context(ctx: Registry.Scope)
private suspend fun Schema.isObjectWithDiscriminator(ref: String): Boolean = with(ctx) {
    if (properties != null && discriminator != null && discriminator?.mapping.isNullOrEmpty()) {
        oneOf.isNullOrEmpty() && anyOf.isNullOrEmpty() && hasSubtypes("#/components/schemas/$ref")
    } else properties != null &&
            discriminator?.mapping?.isNotEmpty() == true &&
            discriminator?.mapping?.all { [_, mappingName] ->
                if (ref == mappingName.schemaName()) {
                    true
                } else {
                    val s = peek(mappingName)
                    // `type: object` next to `allOf` adds nothing to its `$ref` member (apple.com:sirikit-cloud-media).
                    s.allOf != null && s.type.let {
                        it == null || it == Schema.Type.Basic.Object ||
                            (it is Schema.Type.Array && it.types == listOf(Schema.Type.Basic.Object))
                    }
                }
            } ?: false
}

context(ctx: Registry.Scope)
suspend fun ResolvedSchema.description(): String? = with(ctx) {
    tailrec suspend fun ReferenceOr<String>?.get(): String? = when (this) {
        is ReferenceOr.Value -> value
        null -> null
        is ReferenceOr.Reference ->
            copy(
                ref =
                    if (ref.endsWith("/description")) ref.dropLast("/description".length) else ref
            ).peek().description.get()
    }

    when (this@description) {
        is Reference -> this@description.schema.description.get()
        is Value -> this@description.schema.description.get()
        is ResolvedSchema.Recursive -> this@description.schema.description.get()
    }
}

/**
 * The JSON Schema boolean schema (`true` accepts any value, `false` accepts none) this schema is,
 * following a `$ref`, or `null` when it is a regular schema.
 */
context(ctx: Registry.Scope)
suspend fun ReferenceOr<Schema>.booleanSchema(): Boolean? = peek().booleanSchema
