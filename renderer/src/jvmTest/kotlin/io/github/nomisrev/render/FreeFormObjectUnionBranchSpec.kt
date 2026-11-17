package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * A union branch that is a free-form object, `type: object` without properties and with `additionalProperties`
 * absent or `true`, is a `JsonObject` case: it decodes any object that no typed object case decodes, and no other
 * kind of value. `B` is github's `Deployment.payload` (`oneOf [{type: object, additionalProperties: true},
 * {type: string}]`) in short; `Owner` tries `User` first; `Anything` has a branch without `type`, which still decodes
 * any value. `FreeFormObjectUnionBranchRuntimeTest` decodes and encodes them.
 */
val freeFormObjectUnionBranchSpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/deployment": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/B" } } } } } } },
            "/account": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Owner" } } } } } } },
            "/blob": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Anything" } } } } } } }
          },
          "components": {
            "schemas": {
              "B": { "oneOf": [{ "type": "object" }, { "type": "string" }] },
              "Owner": { "anyOf": [{ "$ref": "#/components/schemas/User" }, { "type": "object" }] },
              "Anything": { "oneOf": [{}, { "type": "string" }] },
              "User": {
                "type": "object",
                "required": ["id"],
                "properties": { "id": { "type": "integer" }, "name": { "type": "string" } }
              }
            }
          }
        }
        """.trimIndent(),
        "client/freeformobject-union-branch"
    )
}
