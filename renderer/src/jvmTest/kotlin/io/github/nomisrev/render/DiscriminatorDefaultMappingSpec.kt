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
 * - `Animal`: a base whose children extend it through `allOf`, and whose default is the base itself: its `Default`
 *   case, with the base's properties and the tag.
 * - `Vehicle`: such a base whose default is one of its children, `OtherVehicle`, which keeps the tag.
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
            "/animals": { "get": { "responses": { "200": { "description": "ok", "content": {
              "application/json": { "schema": { "$ref": "#/components/schemas/Animal" } } } } } } },
            "/vehicles": { "get": { "responses": { "200": { "description": "ok", "content": {
              "application/json": { "schema": { "$ref": "#/components/schemas/Vehicle" } } } } } } },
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
              "Animal": { "type": "object", "required": ["species"],
                "properties": { "species": { "type": "string" }, "name": { "type": "string" } },
                "discriminator": { "propertyName": "species",
                  "mapping": { "feline": "#/components/schemas/Feline" },
                  "defaultMapping": "#/components/schemas/Animal" } },
              "Feline": { "allOf": [{ "$ref": "#/components/schemas/Animal" },
                { "type": "object", "properties": { "meows": { "type": "boolean" } } }] },
              "Vehicle": { "type": "object", "required": ["kind"],
                "properties": { "kind": { "type": "string" }, "wheels": { "type": "integer" } },
                "discriminator": { "propertyName": "kind",
                  "mapping": { "car": "#/components/schemas/Car" },
                  "defaultMapping": "#/components/schemas/OtherVehicle" } },
              "Car": { "allOf": [{ "$ref": "#/components/schemas/Vehicle" },
                { "type": "object", "properties": { "doors": { "type": "integer" } } }] },
              "OtherVehicle": { "allOf": [{ "$ref": "#/components/schemas/Vehicle" },
                { "type": "object", "properties": { "label": { "type": "string" } } }] },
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
