package io.github.nomisrev.openapi.transformers

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.hasNullEnumMember
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.ResolvedSchema
import io.github.nomisrev.openapi.registry.description
import io.github.nomisrev.openapi.registry.isNull

/**
 * The model of the null type, `type: "null"` (OpenAPI 3.1): a type like any other, whose only value is `null`
 * ([Model.FreeFormJson.isNull]). It is not nullable: `null` is its value.
 *
 * The other keywords of the schema still apply. A `oneOf` / `anyOf` next to it with a branch that admits `null`
 * leaves `null` as the only value. Without such a branch no value is valid, which is an error that says how to write
 * "one of the branches, or `null`": the schema is not repaired into that (vercel.com writes
 * `{type: "null", oneOf: [string, number]}`).
 */
context(ctx: Registry.Scope)
internal suspend fun ResolvedSchema.nullType(): Model {
    for ([keyword, branches] in listOf("oneOf" to schema.oneOf, "anyOf" to schema.anyOf)) {
        if (branches.isNullOrEmpty() || branches.any { it.admitsNull() }) continue
        error(
            "Schema ${name.describe()}: `type: \"null\"` next to `$keyword` admits only `null`, and no branch of the " +
                "`$keyword` admits `null`, so no value is valid. For a value that is one of the branches or `null`, " +
                "remove `type` and add the branch { \"type\": \"null\" } to the `$keyword`."
        )
    }
    return Model.FreeFormJson(description(), null, isNullable = false, title = schema.title, isNull = true)
}

context(ctx: Registry.Scope)
private suspend fun ReferenceOr<Schema>.admitsNull(): Boolean = with(ctx) {
    val schema = peek()
    schema.isNull() || schema.nullable == true || schema.hasNullEnumMember() ||
        (schema.type as? Schema.Type.Array)?.types?.contains(Schema.Type.Basic.Null) == true
}
