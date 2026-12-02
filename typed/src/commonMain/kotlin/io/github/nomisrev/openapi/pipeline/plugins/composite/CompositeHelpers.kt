package io.github.nomisrev.openapi.pipeline.plugins.composite

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.ResolvedSchema
import io.github.nomisrev.openapi.registry.description
import io.github.nomisrev.openapi.registry.isNull
import io.github.nomisrev.openapi.registry.peek
import io.github.nomisrev.openapi.registry.schemaName
import io.github.nomisrev.openapi.registry.valueShape
import io.github.nomisrev.openapi.transformers.withoutUnionListing
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.routes.SchemaContext

context(ctx: Registry.Scope)
internal suspend fun ResolvedSchema.flattenNull(
    schemas: List<ReferenceOr<Schema>>,
    build: suspend (List<ReferenceOr<Schema>>) -> Model,
): Model {
    val nonNullSchemas = schemas.filterNot { it.peek().isNull() }
    require(nonNullSchemas.isNotEmpty()) {
        "Null should always be resolved to result in nullable types. Please report this bug. $schema"
    }
    val model = build(nonNullSchemas)
    return model.with(
        description = description() ?: model.description,
        isNullable = true,
        title = schema.title ?: model.title
    )
}

context(ctx: Registry.Scope)
internal suspend fun ResolvedSchema.flattenedSingleNullableBranch(
    branch: ReferenceOr<Schema>,
    context: SchemaContext,
): Model = when (branch) {
    is ReferenceOr.Reference -> singleBranch(branch, context)
    is ReferenceOr.Value<Schema> -> when (this) {
        is ResolvedSchema.Reference -> ctx.registry().engine.transform(
            ctx,
            ctx.registry(),
            ResolvedSchema.Reference(reference, branch.value),
            context,
            true
        )

        is ResolvedSchema.Recursive -> ctx.registry().engine.transform(
            ctx,
            ctx.registry(),
            ResolvedSchema.Recursive(name, branch.value),
            context,
            true
        )

        is ResolvedSchema.Value -> branch.toModel(name, context)
    }
}

/**
 * Models the only (non-null) branch of a composite schema.
 * A named component whose only branch is a `$ref`, `anyOf`/`oneOf`/`allOf: [{$ref: X}]` or
 * `anyOf`/`oneOf`/`allOf: [{$ref: X}, {type: null}]`, is its own type named after the component: model X's schema
 * under the component's name. Resolving the `$ref` instead yields X's own model, so X is generated twice and the
 * component, which `$ref`s to it still name, never is.
 * An inline (unnamed) single branch is X itself.
 */
context(ctx: Registry.Scope)
internal suspend fun ResolvedSchema.singleBranch(
    branch: ReferenceOr<Schema>,
    context: SchemaContext,
): Model = when (this) {
    is ResolvedSchema.Reference if branch is ReferenceOr.Reference -> {
        requireNoAliasCycle(branch, throughAllOf = false)
        ctx.registry().engine.transform(
            ctx,
            ctx.registry(),
            ResolvedSchema.Reference(reference, branch.peek()),
            context,
            true
        )
    }

    else -> branch.toModel(name, context)
}

/**
 * Rejects a named component that is only an alias of [target] when following the aliases leads back to a schema of
 * the chain: `A: {oneOf: [{$ref: B}]}` next to `B: {oneOf: [{$ref: A}]}`. No schema of the cycle says what a value is,
 * and modelling one as the other never ends. [throughAllOf] says whether the component is the `allOf` of [target]:
 * a base that lists the schema that is an `allOf` of it ends the chain, since for that schema it is its other keywords
 * ([withoutUnionListing]).
 */
context(ctx: Registry.Scope)
internal suspend fun ResolvedSchema.Reference.requireNoAliasCycle(
    target: ReferenceOr.Reference,
    throughAllOf: Boolean,
) {
    val seen = mutableListOf(schema)
    val names = mutableListOf(reference.name)
    var current = schema
    var next: Pair<ReferenceOr.Reference, Boolean>? = target to throughAllOf
    while (next != null) {
        val [reference, isAllOf] = next
        val aliased = reference.peek().let { if (isAllOf) it.withoutUnionListing(current) else it }
        names += reference.ref.schemaName()
        require(aliased !in seen) {
            "Schema '${names.first()}' is only an alias of itself (${names.joinToString(" -> ")}): no schema of the " +
                "cycle says what a value is."
        }
        seen += aliased
        current = aliased
        next = aliased.aliasedRefOrNull()
    }
}

/**
 * The `$ref` this schema is only an alias of, and whether it is its `allOf`: the single member of its `allOf`, `oneOf`
 * and `anyOf` that is not `null`, next to no keyword that shapes a value.
 */
context(ctx: Registry.Scope)
private suspend fun Schema.aliasedRefOrNull(): Pair<ReferenceOr.Reference, Boolean>? {
    if (valueShape() != null) return null
    val member = listOfNotNull(allOf, oneOf, anyOf).flatten().filterNot { it.peek().isNull() }.singleOrNull()
    return (member as? ReferenceOr.Reference)?.let { it to !allOf.isNullOrEmpty() }
}
