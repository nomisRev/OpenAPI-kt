package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * A value validates against `anyOf` when it validates against one branch or more, so object branches that can both
 * hold for one value are one type with the properties of each (`issues/anyof-of-objects-read-as-oneof.md`).
 * `AnyOfCombinedRuntimeTest` decodes and encodes them.
 *
 * - `Source`: a card or a bank account, or both: one object, every property optional.
 * - `Account`: both branches require `id`: it is required of the object.
 * - `Payment`: `$ref` branches: the object is named after the `anyOf`, not after a branch.
 * - `Pet`: the branches have a tag of their own, so no value is both: still a union.
 * - `SourceOrToken`: a string next to the two objects: a union of the string and the one object.
 * - `Measure`: `value` is a string in one branch and a number in the other: either, in the one object.
 */
val anyOfCombinedSpec by testSuite {
    renderSpec(
        anyOfCombinedDocument,
        "client/anyof-combined",
    ) { apiTree, config -> apiTree.render(config) }
}

private val schemaNames = listOf("Source", "Account", "Payment", "Pet", "SourceOrToken", "Measure")

private val anyOfCombinedPaths = schemaNames.joinToString(",\n") { name ->
    $$"""
    "/$${name.replaceFirstChar(Char::lowercase)}s": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "$ref": "#/components/schemas/$$name" } } } } } } }
    """.trimIndent()
}

private const val card =
    """{ "type": "object", "required": ["number"], "properties": { "number": { "type": "string" } } }"""

private const val bank =
    """{ "type": "object", "required": ["iban"], "properties": { "iban": { "type": "string" } } }"""

private val anyOfCombinedDocument = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            $$anyOfCombinedPaths
          },
          "components": {
            "schemas": {
              "Source": { "anyOf": [$$card, $$bank] },
              "Account": { "anyOf": [
                { "type": "object", "required": ["id", "number"],
                  "properties": { "id": { "type": "string" }, "number": { "type": "string" } } },
                { "type": "object", "required": ["id", "iban"],
                  "properties": { "id": { "type": "string" }, "iban": { "type": "string" } } }
              ] },
              "Card": $$card,
              "Bank": $$bank,
              "Payment": { "anyOf": [{ "$ref": "#/components/schemas/Card" }, { "$ref": "#/components/schemas/Bank" }] },
              "Pet": { "anyOf": [
                { "type": "object", "required": ["kind"], "properties": {
                  "kind": { "type": "string", "enum": ["cat"] }, "meows": { "type": "boolean" } } },
                { "type": "object", "required": ["kind"], "properties": {
                  "kind": { "type": "string", "enum": ["dog"] }, "barks": { "type": "boolean" } } }
              ] },
              "SourceOrToken": { "anyOf": [{ "type": "string" }, $$card, $$bank] },
              "Measure": { "anyOf": [
                { "type": "object", "properties": { "value": { "type": "string" }, "unit": { "type": "string" } } },
                { "type": "object", "properties": { "value": { "type": "number" }, "scale": { "type": "integer" } } }
              ] }
            }
          }
        }
        """.trimIndent()
