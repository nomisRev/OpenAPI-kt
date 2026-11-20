package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * The null type (`type: "null"`, OpenAPI 3.1) is generated as `JsonNull` (`issues/null-type-schema-crash.md`):
 * `Holder.always` is required and always `null`, `Holder.maybe` is absent or `null` (vercel.com's
 * `joinedFrom.ssoUserId`), `Holder.viaRef` is a `$ref` to a component of the null type, which declares no class,
 * `Holder.list` is an array of `null`s and `Holder.spelled` writes it as `type: ["null"]`. The query parameter
 * `nothing` has no value to send and is left out. `NullTypeRuntimeTest` decodes and encodes the golden.
 */
val nullTypeSpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/holders": { "post": {
              "parameters": [
                { "name": "nothing", "in": "query", "schema": { "type": "null" } },
                { "name": "limit", "in": "query", "schema": { "type": "integer" } }
              ],
              "requestBody": { "required": true, "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Holder" } } } },
              "responses": { "200": { "description": "ok", "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Holder" } } } } } } }
          },
          "components": {
            "schemas": {
              "Nothing": { "type": "null", "description": "Always null." },
              "Holder": {
                "type": "object",
                "properties": {
                  "always": { "type": "null" },
                  "maybe": { "type": "null" },
                  "viaRef": { "$ref": "#/components/schemas/Nothing" },
                  "list": { "type": "array", "items": { "type": "null" } },
                  "spelled": { "type": ["null"] },
                  "id": { "type": "string" }
                },
                "required": ["always"]
              }
            }
          }
        }
        """.trimIndent(),
        "client/nulltype",
    )
}
