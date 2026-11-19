package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * Enums without a `type` whose members are JSON primitives of different JSON types are closed Kotlin enums whose
 * `value` is the member as a `JsonPrimitive`, with a serializer that reads and writes that JSON value.
 * `JsonPrimitiveEnumRuntimeTest` decodes and encodes them and checks every parameter on the wire.
 *
 * - `Mixed`: `["a", "1", 1, 1.5, true, "true"]`, where the string `"1"` and the number `1` (and `"true"` and `true`)
 *   are different members with different entry names.
 * - `Switch`: `["on", "off", 0, 1, null]`, nullable because of its `null` member.
 * - `Holder`: `Mixed` as an optional and a required property, in an array and a map; `Switch`; required inline enums
 *   with a `default` (`1`, `"1"`, `true`); union cases `ByInteger: oneOf [Mixed, integer]` and
 *   `ByString: oneOf [Pair, string]` (`Pair: ["x", 2]`).
 * - `/sends/{mode}`: query (`$ref` and inline with a `default`), header and cookie parameters, a path parameter of an
 *   inline `["fast", 1]`, and `Mixed` as the request and the response body. `/fields`: a form field `[true, "x", 0]`.
 */
val jsonPrimitiveEnumSpec by testSuite {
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
            "/sends/{mode}": { "post": {
              "parameters": [
                { "name": "mode", "in": "path", "required": true, "schema": { "enum": ["fast", 1] } },
                { "name": "q", "in": "query", "schema": { "$ref": "#/components/schemas/Mixed" } },
                { "name": "d", "in": "query", "schema": { "enum": ["a", 1], "default": 1 } },
                { "name": "X-Mixed", "in": "header", "schema": { "$ref": "#/components/schemas/Mixed" } },
                { "name": "c", "in": "cookie", "schema": { "$ref": "#/components/schemas/Mixed" } }
              ],
              "requestBody": { "required": true, "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Mixed" } } } },
              "responses": { "200": { "description": "ok", "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Mixed" } } } } } } },
            "/fields": { "post": {
              "requestBody": { "required": true, "content": {
                "application/x-www-form-urlencoded": { "schema": {
                  "type": "object", "required": ["flag"],
                  "properties": { "flag": { "enum": [true, "x", 0] } } } } } },
              "responses": { "204": { "description": "ok" } } } }
          },
          "components": {
            "schemas": {
              "Mixed": { "enum": ["a", "1", 1, 1.5, true, "true"] },
              "Switch": { "enum": ["on", "off", 0, 1, null] },
              "Pair": { "enum": ["x", 2] },
              "ByInteger": { "oneOf": [{ "$ref": "#/components/schemas/Mixed" }, { "type": "integer" }] },
              "ByString": { "oneOf": [{ "$ref": "#/components/schemas/Pair" }, { "type": "string" }] },
              "Holder": {
                "type": "object",
                "required": ["required", "byNumber", "byText", "byFlag"],
                "properties": {
                  "mixed": { "$ref": "#/components/schemas/Mixed" },
                  "required": { "$ref": "#/components/schemas/Mixed" },
                  "list": { "type": "array", "items": { "$ref": "#/components/schemas/Mixed" } },
                  "map": { "type": "object", "additionalProperties": { "$ref": "#/components/schemas/Mixed" } },
                  "switch": { "$ref": "#/components/schemas/Switch" },
                  "byNumber": { "enum": ["a", 1], "default": 1 },
                  "byText": { "enum": ["1", 1], "default": "1" },
                  "byFlag": { "enum": [1, true], "default": true },
                  "byInteger": { "$ref": "#/components/schemas/ByInteger" },
                  "byString": { "$ref": "#/components/schemas/ByString" }
                }
              }
            }
          }
        }
        """.trimIndent(),
        "client/json-primitive-enum",
    )
}
