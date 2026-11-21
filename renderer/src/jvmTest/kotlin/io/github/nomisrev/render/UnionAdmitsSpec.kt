package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * Slice 1 of `issues/design-union-admits-predicates.md`: a model that is a case of a union whose decision is not exact
 * gets a check, `admitsX(value: JsonElement, json: Json): Boolean`, next to its class, and so does every model its
 * values contain. `UnionAdmitsRuntimeTest` proves that each check accepts exactly what the serializer reads.
 *
 * `Trigger` is `Everything` next to any object: its decision is not exact (a key selects `Everything`), so `Everything`
 * is checked, and through its properties one model of every kind:
 * - objects: `Pet` (each way a property is declared: required, nullable, optional, with a default, an enum),
 *   `Owner`, `Open` (any additional property), `Counted` (additional properties of integers), `Empty`;
 * - a map (`Labels`), arrays (`Pets`, `Rows` of nullable items, `Blob` of bytes);
 * - enums: of strings (`Color`, `Nully` with a member spelled `null`, `MaybeColor` with a `null` member), of
 *   integers (`Level`, `Big`), of numbers (`Ratio`, `Portion`), of booleans (`Flag`) and of JSON values (`Loose`);
 * - each primitive and format under a name of its own (`Name`, `Count`, `Total`, `Amount`, `Fraction`, `Truth`,
 *   `Moment`, `Day`, `Key`), and a nullable one (`MaybeName`);
 * - unions: by the kind (`Id`), an open enum (`OpenColor`), by a discriminator (`Payment`);
 * - a discriminated base (`Animal`).
 * No union uses a check yet.
 */
val unionAdmitsSpec by testSuite {
    renderSpec(unionAdmitsDocument, "client/union-admits") { apiTree, config -> apiTree.render(config) }
}

private val properties = listOf(
    "Pet", "Owner", "Open", "Counted", "Empty", "Labels", "Pets", "Rows", "Blob", "Color", "Nully", "MaybeColor", "Level",
    "Big", "Ratio", "Portion", "Flag", "Loose", "Name", "Count", "Total", "Amount", "Fraction", "Truth", "Moment", "Day",
    "Key", "MaybeName", "Id", "OpenColor", "Payment", "Animal",
)

private fun response(name: String): String = $$"""
    "/$${name.lowercase()}s": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "$ref": "#/components/schemas/$$name" } } } } } } }
    """.trimIndent()

private val everything = properties.joinToString(",\n") { name ->
    $$""""$${name.replaceFirstChar(Char::lowercase)}": { "$ref": "#/components/schemas/$$name" }"""
}

private val unionAdmitsDocument = $$"""
    {
      "openapi": "3.1.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": { $${response("Trigger")}, $${response("Everything")} },
      "components": {
        "schemas": {
          "Trigger": { "oneOf": [ { "$ref": "#/components/schemas/Everything" }, { "type": "object" } ] },
          "Everything": { "type": "object", "properties": { $$everything } },
          "Pet": { "type": "object", "required": ["name", "tag", "home", "state", "maybeMood"], "properties": {
            "name": { "type": "string" },
            "age": { "type": "integer", "format": "int32" },
            "tag": { "type": ["string", "null"] },
            "nick": { "type": ["string", "null"] },
            "home": { "type": "string", "default": "kennel" },
            "weight": { "type": "number", "default": 1.5 },
            "state": { "$ref": "#/components/schemas/Color" },
            "mood": { "$ref": "#/components/schemas/Color" },
            "maybeMood": { "type": ["string", "null"], "enum": ["happy", "sad", null] },
            "laterMood": { "type": ["string", "null"], "enum": ["happy", "sad", null] },
            "owner": { "$ref": "#/components/schemas/Owner" },
            "toys": { "type": "array", "items": { "type": "string" } },
            "scores": { "type": "object", "additionalProperties": { "type": "integer", "format": "int32" } },
            "anything": {}
          } },
          "Owner": { "type": "object", "required": ["id"], "properties": { "id": { "type": "integer", "format": "int64" } } },
          "Open": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } },
            "additionalProperties": true },
          "Counted": { "type": "object", "properties": { "name": { "type": "string" } },
            "additionalProperties": { "type": "integer", "format": "int32" } },
          "Empty": { "type": "object", "additionalProperties": false },
          "Labels": { "type": "object", "additionalProperties": { "$ref": "#/components/schemas/Owner" } },
          "Pets": { "type": "array", "items": { "$ref": "#/components/schemas/Owner" } },
          "Rows": { "type": "array", "items": { "type": "array", "items": { "type": ["string", "null"] } } },
          "Blob": { "type": "string", "format": "byte" },
          "Color": { "type": "string", "enum": ["red", "green"] },
          "Nully": { "type": "string", "enum": ["null", "a"] },
          "MaybeColor": { "type": ["string", "null"], "enum": ["red", "green", null] },
          "Level": { "type": "integer", "format": "int32", "enum": [1, 2, 3] },
          "Big": { "type": "integer", "format": "int64", "enum": [1, 9007199254740993] },
          "Ratio": { "type": "number", "enum": [0.5, 1, 1.5] },
          "Portion": { "type": "number", "format": "float", "enum": [0.5, 1] },
          "Flag": { "type": "boolean", "enum": [true] },
          "Loose": { "enum": ["a", 1, 1.5, true] },
          "Name": { "type": "string" },
          "Count": { "type": "integer", "format": "int32" },
          "Total": { "type": "integer", "format": "int64" },
          "Amount": { "type": "number" },
          "Fraction": { "type": "number", "format": "float" },
          "Truth": { "type": "boolean" },
          "Moment": { "type": "string", "format": "date-time" },
          "Day": { "type": "string", "format": "date" },
          "Key": { "type": "string", "format": "uuid" },
          "MaybeName": { "type": ["string", "null"] },
          "Id": { "oneOf": [ { "type": "string" }, { "type": "integer", "format": "int64" } ] },
          "OpenColor": { "anyOf": [ { "$ref": "#/components/schemas/Color" }, { "type": "string" } ] },
          "Payment": { "oneOf": [ { "$ref": "#/components/schemas/Card" }, { "$ref": "#/components/schemas/Bank" } ],
            "discriminator": { "propertyName": "type", "mapping": {
              "card": "#/components/schemas/Card", "bank": "#/components/schemas/Bank" } } },
          "Card": { "type": "object", "required": ["type", "number"], "properties": {
            "type": { "type": "string", "enum": ["card"] }, "number": { "type": "string" } } },
          "Bank": { "type": "object", "required": ["type", "iban"], "properties": {
            "type": { "type": "string", "enum": ["bank"] }, "iban": { "type": "string" } } },
          "Animal": { "type": "object", "required": ["kind"], "properties": { "kind": { "type": "string" } },
            "discriminator": { "propertyName": "kind", "mapping": {
              "cat": "#/components/schemas/Cat", "dog": "#/components/schemas/Dog" } } },
          "Cat": { "allOf": [ { "$ref": "#/components/schemas/Animal" },
            { "type": "object", "required": ["meow"], "properties": { "meow": { "type": "string" } } } ] },
          "Dog": { "allOf": [ { "$ref": "#/components/schemas/Animal" },
            { "type": "object", "properties": { "bark": { "type": "string" } } } ] }
        }
      }
    }
    """.trimIndent()
