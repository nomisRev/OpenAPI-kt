package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * `properties` declared next to a `oneOf` / `anyOf` are properties of every case
 * (`issues/union-sibling-properties-dropped.md`). `UnionSiblingPropertiesRuntimeTest` decodes and encodes them.
 *
 * - `Result` (snyk.io): `issue`, `fixed` and `detail` next to `oneOf: [{projects}, {project}]`. They are members of
 *   the sealed interface, and the inline type of `detail` is declared once, by the union.
 * - `EntityData` (wealthreader.com): an `anyOf` whose branches can both hold: one object with the properties next to
 *   it and of each branch (`AnyOfCombinedSpec`).
 * - `CheckRun` (github.com): the branches narrow `status`, declared next to them, and one requires `conclusion`.
 *   `name` and `conclusion` are members of the interface (`conclusion` nullable, and not in the case that requires
 *   it); `status` is not, since each case has its own enum.
 * - `ReadyToPay` (rebilly.com): `$ref` branches: each case is a class of its own, with `websiteId` and the
 *   properties of its `$ref`.
 * - `Record` (vercel.com): the branches declare `kind` themselves: they stay the `$ref`s they are.
 * - `Transaction` (wealthreader.com): the branches add nothing: the object of the properties.
 * - `Statement` (gerermesaffaires.com): only `required` next to the union: required of each case that declares the
 *   property.
 * - `Notice`: `$ref` branches that declare `id` and `sent` themselves: they stay the classes they are, and the cases
 *   that wrap them have the members of the interface.
 * - `Code`, `Level`: `type` next to the union is the type of a branch that declares none: an enum or a `uuid` of
 *   strings, an integer or an enum of integers.
 * - `Rates` (shipengine.com): `allOf` next to the `oneOf` (`issues/allof-next-to-oneof-drops-the-branches.md`): each
 *   case has the properties of the `allOf` members and of its branch, and requires its own of the two `required`
 *   names.
 */
val unionSiblingPropertiesSpec by testSuite {
    renderSpec(
        unionSiblingPropertiesDocument,
        "client/union-sibling-properties",
    ) { apiTree, config -> apiTree.render(config) }
}

private val unionNames = listOf("Result", "EntityData", "CheckRun", "ReadyToPay", "Record", "Transaction", "Statement", "Rates", "Notice", "Code", "Level")

private val unionSiblingPropertiesPaths = unionNames.joinToString(",\n") { name ->
    $$"""
    "/$${name.replaceFirstChar(Char::lowercase)}s": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "$ref": "#/components/schemas/$$name" } } } } } } }
    """.trimIndent()
}

private val unionSiblingPropertiesDocument = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            $$unionSiblingPropertiesPaths
          },
          "components": {
            "schemas": {
              "Result": {
                "type": "object",
                "required": ["issue"],
                "properties": {
                  "issue": { "type": "string" },
                  "fixed": { "type": "boolean" },
                  "detail": { "type": "object", "properties": { "url": { "type": "string" } } }
                },
                "oneOf": [
                  { "title": "ForProjects", "required": ["projects"],
                    "properties": { "projects": { "type": "array", "items": { "type": "string" } } } },
                  { "title": "ForProject", "required": ["project"], "properties": { "project": { "type": "string" } } }
                ]
              },
              "EntityData": {
                "type": "object",
                "required": ["success"],
                "properties": { "success": { "type": "boolean" } },
                "anyOf": [
                  { "title": "Portfolios",
                    "properties": { "portfolios": { "type": "array", "items": { "type": "string" } } } },
                  { "title": "Accounts", "properties": { "accounts": { "type": "array", "items": { "type": "string" } } } }
                ]
              },
              "CheckRun": {
                "type": "object",
                "required": ["name"],
                "properties": {
                  "name": { "type": "string" },
                  "status": { "type": "string", "enum": ["queued", "in_progress", "completed"] },
                  "conclusion": { "type": "string" }
                },
                "oneOf": [
                  { "properties": { "status": { "enum": ["completed"] } }, "required": ["status", "conclusion"],
                    "additionalProperties": true },
                  { "properties": { "status": { "enum": ["queued", "in_progress"] } }, "additionalProperties": true }
                ]
              },
              "Amount": { "type": "object", "required": ["amount"], "properties": { "amount": { "type": "number" } } },
              "Items": { "type": "object", "required": ["items"],
                "properties": { "items": { "type": "array", "items": { "type": "string" } } } },
              "ReadyToPay": {
                "type": "object",
                "required": ["websiteId"],
                "properties": { "websiteId": { "type": "string" } },
                "oneOf": [{ "$ref": "#/components/schemas/Amount" }, { "$ref": "#/components/schemas/Items" }]
              },
              "A": { "type": "object", "required": ["kind", "value"],
                "properties": { "kind": { "type": "string", "enum": ["A"] }, "value": { "type": "string" } } },
              "Mx": { "type": "object", "required": ["kind", "priority"],
                "properties": { "kind": { "type": "string", "enum": ["MX"] }, "priority": { "type": "integer" } } },
              "Record": {
                "required": ["kind"],
                "properties": { "kind": { "type": "string" } },
                "oneOf": [{ "$ref": "#/components/schemas/A" }, { "$ref": "#/components/schemas/Mx" }]
              },
              "Statement": {
                "required": ["documentId"],
                "oneOf": [
                  { "title": "Balance", "type": "object",
                    "properties": { "documentId": { "type": "string" }, "balance": { "type": "number" } } },
                  { "title": "Authored", "type": "object",
                    "properties": { "documentId": { "type": "string" }, "author": { "type": "string" } } }
                ]
              },
              "RateOptions": { "type": "object", "properties": {
                "rate_options": { "type": "object", "properties": { "carrier": { "type": "string" } } } } },
              "ShipmentIdRequest": { "type": "object", "properties": { "shipment_id": { "type": "string" } } },
              "ShipmentRequest": { "type": "object", "properties": { "shipment": { "type": "string" } } },
              "Rates": {
                "type": "object",
                "additionalProperties": false,
                "required": ["shipment_id", "shipment"],
                "allOf": [{ "$ref": "#/components/schemas/RateOptions" }],
                "oneOf": [
                  { "$ref": "#/components/schemas/ShipmentIdRequest" },
                  { "$ref": "#/components/schemas/ShipmentRequest" }
                ]
              },
              "Email": { "type": "object", "required": ["id", "address"], "properties": {
                "id": { "type": "string" }, "sent": { "type": "boolean" }, "address": { "type": "string" } } },
              "Sms": { "type": "object", "required": ["id", "sent", "number"], "properties": {
                "id": { "type": "string" }, "sent": { "type": "boolean" }, "number": { "type": "string" } } },
              "Notice": {
                "required": ["id"],
                "properties": { "id": { "type": "string" }, "sent": { "type": "boolean" } },
                "oneOf": [{ "$ref": "#/components/schemas/Email" }, { "$ref": "#/components/schemas/Sms" }]
              },
              "Code": { "type": "string", "oneOf": [{ "enum": ["a", "b"] }, { "format": "uuid" }] },
              "Level": { "type": "integer", "oneOf": [{ "minimum": 0, "maximum": 10 }, { "enum": [99] }] },
              "Transaction": {
                "type": "object",
                "required": ["uuid"],
                "properties": { "uuid": { "type": "string" }, "isin": { "type": "string" }, "dgs": { "type": "string" } },
                "oneOf": [
                  { "properties": { "isin": { "type": "string" } } },
                  { "properties": { "dgs": { "type": "string" } } }
                ]
              }
            }
          }
        }
        """.trimIndent()
