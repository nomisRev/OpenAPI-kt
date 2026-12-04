package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * An object whose values are any JSON (`type: object` with `additionalProperties: {}`, or a value schema that is any
 * JSON) is a `JsonObject`, like an array of any JSON is a `JsonArray`: `Map<String, V>` is only for values with a
 * schema of their own, and `JsonElement` for a value of any kind. `Holder.anything` and `Holder.items` are such
 * objects, `Holder.maybe` a nullable optional one and `Holder.nullables` one whose values are nullable;
 * `Holder.labels` keeps `Map<String, String>`. `Extended` has properties and any JSON as additional properties.
 * `Payload` has such an object as a union branch; `Mixed` has it next to a free-form object branch, which admits the
 * same values and is one case. `AnyJsonMapRuntimeTest` decodes and encodes them.
 */
val anyJsonMapSpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.0.3",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/holders": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Holder" } } } } } } },
            "/extensions": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Extended" } } } } } } },
            "/payloads": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Payload" } } } } } } },
            "/mixtures": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Mixed" } } } } } } }
          },
          "components": {
            "schemas": {
              "Holder": {
                "type": "object",
                "required": ["anything"],
                "properties": {
                  "anything": { "type": "object", "additionalProperties": true },
                  "labels": { "type": "object", "additionalProperties": { "type": "string" } },
                  "maybe": { "type": "object", "additionalProperties": true, "nullable": true },
                  "nullables": { "type": "object", "additionalProperties": { "nullable": true } },
                  "items": { "type": "array", "items": { "type": "object", "additionalProperties": {} } }
                }
              },
              "Extended": {
                "type": "object",
                "required": ["name"],
                "properties": { "name": { "type": "string" } },
                "additionalProperties": {}
              },
              "Payload": { "oneOf": [{ "type": "object", "additionalProperties": {} }, { "type": "string" }] },
              "Mixed": {
                "oneOf": [{ "type": "object", "additionalProperties": {} }, { "type": "object" }, { "type": "integer" }]
              }
            }
          }
        }
        """.trimIndent(),
        "client/any-json-map"
    )
}
