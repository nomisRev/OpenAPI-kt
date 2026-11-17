package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * A discriminated base with `additionalProperties: true` whose subtypes `Cat` and `Dog` declare none of their own, and
 * whose mapping lists the base itself (`Default`). A value of `Cat` validates against `Pet` too (its `allOf`), so every
 * case has the base's `additionalProperties`: an `additional` map, filled from the keys that are not properties, which
 * the case's serializer writes back next to the tag. `DiscriminatedAdditionalPropertiesRuntimeTest` decodes and encodes
 * each case.
 */
val discriminatedAdditionalPropertiesSpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.0.3",
          "info": { "title": "Pets", "version": "1" },
          "paths": {
            "/pets": {
              "get": {
                "responses": { "200": { "description": "ok", "content": { "application/json": {
                  "schema": { "type": "array", "items": { "$ref": "#/components/schemas/Pet" } } } } } }
              }
            },
            "/cats/{id}": {
              "get": {
                "parameters": [ { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } } ],
                "responses": { "200": { "description": "ok", "content": { "application/json": {
                  "schema": { "$ref": "#/components/schemas/Cat" } } } } }
              }
            }
          },
          "components": { "schemas": {
            "Pet": {
              "type": "object",
              "required": ["petType", "name"],
              "properties": { "petType": { "type": "string" }, "name": { "type": "string" } },
              "additionalProperties": true,
              "discriminator": { "propertyName": "petType",
                "mapping": {
                  "Pet": "#/components/schemas/Pet",
                  "cat": "#/components/schemas/Cat",
                  "dog": "#/components/schemas/Dog"
                } }
            },
            "Cat": { "allOf": [ { "$ref": "#/components/schemas/Pet" },
              { "type": "object", "properties": { "huntingSkill": { "type": "string" } } } ] },
            "Dog": { "allOf": [ { "$ref": "#/components/schemas/Pet" },
              { "type": "object", "properties": { "packSize": { "type": "integer" } } } ] }
          } }
        }
        """.trimIndent(),
        "client/discriminated-additional-properties",
    )
}
