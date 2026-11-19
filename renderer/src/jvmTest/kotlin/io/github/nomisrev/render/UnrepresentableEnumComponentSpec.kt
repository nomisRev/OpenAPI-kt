package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * Component enums that cannot be Kotlin enums: `Loose: {enum: ["a", 1]}` (no `type`, members of different JSON types)
 * and `TS: {type: string, enum: ["a", ["x"]]}` (a member that is no primitive). Each is declared as the value class a
 * component of its type without `enum` is: `Loose` around `JsonElement`, `TS` around `String`. Every `$ref` to them
 * refers to that class: properties (optional, required, nullable), array items, map values, a union case
 * (`U: oneOf [Loose, integer]`), request and response bodies, and a query and a header parameter.
 * `UnrepresentableEnumComponentRuntimeTest` decodes and encodes them.
 */
val unrepresentableEnumComponentSpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/holders": { "post": {
              "requestBody": { "required": true, "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Holder" } } } },
              "responses": { "200": { "description": "ok", "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Holder" } } } } } } },
            "/values": { "post": {
              "parameters": [
                { "name": "q", "in": "query", "schema": { "$ref": "#/components/schemas/Loose" } },
                { "name": "X-Ts", "in": "header", "schema": { "$ref": "#/components/schemas/TS" } }
              ],
              "requestBody": { "required": true, "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Loose" } } } },
              "responses": { "200": { "description": "ok", "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Loose" } } } } } } }
          },
          "components": {
            "schemas": {
              "Loose": { "enum": ["a", 1] },
              "TS": { "type": "string", "enum": ["a", ["x"]] },
              "U": { "oneOf": [{ "$ref": "#/components/schemas/Loose" }, { "type": "integer" }] },
              "Holder": {
                "type": "object",
                "required": ["requiredLoose"],
                "properties": {
                  "loose": { "$ref": "#/components/schemas/Loose" },
                  "requiredLoose": { "$ref": "#/components/schemas/Loose" },
                  "nullableLoose": { "anyOf": [{ "$ref": "#/components/schemas/Loose" }, { "type": "null" }] },
                  "list": { "type": "array", "items": { "$ref": "#/components/schemas/Loose" } },
                  "map": { "type": "object", "additionalProperties": { "$ref": "#/components/schemas/Loose" } },
                  "u": { "$ref": "#/components/schemas/U" },
                  "ts": { "$ref": "#/components/schemas/TS" }
                }
              }
            }
          }
        }
        """.trimIndent(),
        "client/mixed-enum-component",
    )
}
