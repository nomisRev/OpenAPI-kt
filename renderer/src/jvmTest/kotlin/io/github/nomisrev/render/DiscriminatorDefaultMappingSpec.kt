package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * OpenAPI 3.2 `discriminator.defaultMapping` (`issues/discriminator-default-mapping-oas32.md`): the case of an object
 * whose discriminating property is absent, or has a value no mapping selects.
 * `DiscriminatorDefaultMappingRuntimeTest` decodes and encodes them.
 *
 * - `Pet`: `cat` and `dog` are mapped, `OtherPet` is the default. `Cat` and `Dog` have no `petType` property: their
 *   serializer writes it. `OtherPet` keeps it, optional, with the tag it was read with.
 * - `Shape`: the default is no branch of the `oneOf`: it is one more case.
 */
val discriminatorDefaultMappingSpec by testSuite {
    renderSpec(
        discriminatorDefaultMappingDocument,
        "client/discriminator-default-mapping",
    ) { apiTree, config -> apiTree.render(config) }
}

private val discriminatorDefaultMappingDocument = $$"""
        {
          "openapi": "3.2.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/pets": { "get": { "responses": { "200": { "description": "ok", "content": {
              "application/json": { "schema": { "$ref": "#/components/schemas/Pet" } } } } } } },
            "/shapes": { "get": { "responses": { "200": { "description": "ok", "content": {
              "application/json": { "schema": { "$ref": "#/components/schemas/Shape" } } } } } } }
          },
          "components": {
            "schemas": {
              "Cat": { "type": "object", "required": ["petType"], "properties": {
                "petType": { "type": "string" }, "meows": { "type": "boolean" } } },
              "Dog": { "type": "object", "required": ["petType"], "properties": {
                "petType": { "type": "string" }, "barks": { "type": "boolean" } } },
              "OtherPet": { "type": "object", "required": ["petType"], "properties": {
                "petType": { "type": "string" }, "name": { "type": "string" } } },
              "Pet": {
                "oneOf": [
                  { "$ref": "#/components/schemas/Cat" },
                  { "$ref": "#/components/schemas/Dog" },
                  { "$ref": "#/components/schemas/OtherPet" }
                ],
                "discriminator": {
                  "propertyName": "petType",
                  "mapping": { "cat": "#/components/schemas/Cat", "dog": "#/components/schemas/Dog" },
                  "defaultMapping": "#/components/schemas/OtherPet"
                }
              },
              "Circle": { "type": "object", "properties": { "radius": { "type": "number" } } },
              "Unknown": { "type": "object", "properties": { "label": { "type": "string" } } },
              "Shape": {
                "oneOf": [{ "$ref": "#/components/schemas/Circle" }],
                "discriminator": {
                  "propertyName": "kind",
                  "mapping": { "circle": "#/components/schemas/Circle" },
                  "defaultMapping": "Unknown"
                }
              }
            }
          }
        }
        """.trimIndent()
