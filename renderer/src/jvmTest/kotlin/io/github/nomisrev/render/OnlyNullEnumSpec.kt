package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * The Django REST framework / drf-spectacular pattern: `NullEnum: {enum: [null]}` and `BlankEnum: {enum: [""]}` as
 * branches next to the real enum (`SourceEnum`). `NullEnum` admits only `null`, so it is a `null` branch, as
 * `{type: null}`: the union is nullable and decided among `SourceEnum` and `BlankEnum`, with no case for `NullEnum`
 * and no free-form fallback. `OnlyNullEnumRuntimeTest` decodes and encodes it.
 *
 * - `Holder.source`: optional, `nullable: true` next to the `oneOf` (the drf spelling).
 * - `Holder.requiredSource`: required, the `oneOf` alone.
 * - `Holder.pair`: `oneOf: [SourceEnum, NullEnum]`, the nullable `SourceEnum`.
 * - `Holder.direct`: a `$ref` to `NullEnum`, which is the nullable free-form JSON it is read as (no class).
 */
val onlyNullEnumSpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.0.3",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/holders": { "post": {
              "requestBody": { "required": true, "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Holder" } } } },
              "responses": { "200": { "description": "ok", "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Holder" } } } } } } }
          },
          "components": {
            "schemas": {
              "SourceEnum": { "type": "string", "enum": ["a", "b"] },
              "BlankEnum": { "enum": [""] },
              "NullEnum": { "enum": [null] },
              "Holder": {
                "type": "object",
                "properties": {
                  "source": { "nullable": true, "oneOf": [
                    { "$ref": "#/components/schemas/SourceEnum" },
                    { "$ref": "#/components/schemas/BlankEnum" },
                    { "$ref": "#/components/schemas/NullEnum" }
                  ] },
                  "requiredSource": { "oneOf": [
                    { "$ref": "#/components/schemas/SourceEnum" },
                    { "$ref": "#/components/schemas/BlankEnum" },
                    { "$ref": "#/components/schemas/NullEnum" }
                  ] },
                  "pair": { "oneOf": [
                    { "$ref": "#/components/schemas/SourceEnum" },
                    { "$ref": "#/components/schemas/NullEnum" }
                  ] },
                  "direct": { "$ref": "#/components/schemas/NullEnum" }
                },
                "required": ["requiredSource"]
              }
            }
          }
        }
        """.trimIndent(),
        "client/drf-enum-branches",
    )
}
