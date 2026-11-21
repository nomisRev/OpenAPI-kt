package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * A structural union of objects that declare the same keys is decided by the value of a property they declare
 * differently ([io.github.nomisrev.openapi.UnionDecision.ByProperty]): slice 5 of
 * `issues/design-deterministic-union-deserializers.md`. `UnionDecisionPropertiesRuntimeTest` decodes and encodes them.
 *
 * - `CountedOrLabelled`: a required `amount` that is an integer or a string, by its kind.
 * - `MaybeCountedOrLabelled`: the integer is nullable, so `null` is that case.
 * - `KnownOrCustom`: an optional `level` that is an enum or any string, by membership; without it, the first case.
 * - `WholeOrFraction`: an optional `total` that is an integer or a number.
 * - `DetailedOrSimple`: an optional `errors` that is an array of objects or of strings, by its first element
 *   (GitHub's `validation-error` next to `validation-error-simple`).
 * - `ByNumberOrByName`: a required `owner` whose own `id` is an integer or a string: a property of a property.
 * - `BoxedOrWrapped`: the property is named `value`, as the variable of the decoded JSON is.
 * - `CountedOrLabelledOrAnything`: next to a free-form case, which an object neither admits is.
 * - `CountedsOrLabelleds`: arrays of them, by the property of the first element.
 * - `AssignedOrUnassigned`: the same shape but for an `app` that only one case admits `null` for
 *   ([io.github.nomisrev.openapi.UnionDecision.ByNullProperty]; GitHub's `assigned-issue-event` next to
 *   `unassigned-issue-event`): `null` is that case, anything else is read by both.
 * - `ValidOrInvalid`: a required `valid` that is the boolean enum `[true]` or `[false]`, declared after a `carrier`
 *   that both cases admit `null` for (ideal-postcodes' `PhoneNumber` next to `InvalidPhoneNumber`): by `valid`,
 *   which tells every object apart.
 * - `OkOrErr`: a required `success` that is `[true]` or `[false]`, next to an optional `data` and `error` of one case
 *   each: by `success`, which every object has, before the keys an object may have with `null`
 *   (`issues/review-allof-oneof-anyof-2026-11-21.md`, finding 5). `V1OrV2`: the same for an integer `version`.
 */
val unionDecisionPropertiesSpec by testSuite {
    renderSpec(
        unionDecisionPropertiesDocument,
        "client/union-decision-properties",
    ) { apiTree, config -> apiTree.render(config) }
}

private val unionNames = listOf(
    "CountedOrLabelled", "MaybeCountedOrLabelled", "KnownOrCustom", "WholeOrFraction", "DetailedOrSimple",
    "ByNumberOrByName", "BoxedOrWrapped", "CountedOrLabelledOrAnything", "CountedsOrLabelleds", "AssignedOrUnassigned",
    "ValidOrInvalid", "OkOrErr", "V1OrV2",
)

private val unionDecisionPropertiesPaths = unionNames.joinToString(",\n") { name ->
    $$"""
    "/$${name.replaceFirstChar(Char::lowercase)}s": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "$ref": "#/components/schemas/$$name" } } } } } } }
    """.trimIndent()
}

private fun union(vararg cases: String): String =
    cases.joinToString(", ", """{ "oneOf": [""", "] }") { $$"""{ "$ref": "#/components/schemas/$$it" }""" }

private fun arrayOf(name: String): String =
    $$"""{ "type": "array", "items": { "$ref": "#/components/schemas/$$name" } }"""

private val unionDecisionPropertiesDocument = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            $$unionDecisionPropertiesPaths
          },
          "components": {
            "schemas": {
              "Counted": { "type": "object", "required": ["amount"], "properties": {
                "amount": { "type": "integer" }, "note": { "type": "string" }
              } },
              "MaybeCounted": { "type": "object", "required": ["amount"], "properties": {
                "amount": { "type": ["integer", "null"] }, "note": { "type": "string" }
              } },
              "Labelled": { "type": "object", "required": ["amount"], "properties": {
                "amount": { "type": "string" }, "note": { "type": "string" }
              } },
              "Known": { "type": "object", "required": ["name"], "properties": {
                "name": { "type": "string" }, "level": { "type": "string", "enum": ["low", "high"] }
              } },
              "Custom": { "type": "object", "required": ["name"], "properties": {
                "name": { "type": "string" }, "level": { "type": "string" }
              } },
              "Whole": { "type": "object", "properties": { "total": { "type": "integer" } } },
              "Fraction": { "type": "object", "properties": { "total": { "type": "number" } } },
              "Problem": { "type": "object", "required": ["code"], "properties": { "code": { "type": "string" } } },
              "Detailed": { "type": "object", "required": ["message"], "properties": {
                "message": { "type": "string" }, "errors": $${arrayOf("Problem")}
              } },
              "Simple": { "type": "object", "required": ["message"], "properties": {
                "message": { "type": "string" }, "errors": { "type": "array", "items": { "type": "string" } }
              } },
              "NumberedOwner": { "type": "object", "required": ["id"], "properties": { "id": { "type": "integer" } } },
              "NamedOwner": { "type": "object", "required": ["id"], "properties": { "id": { "type": "string" } } },
              "ByNumber": { "type": "object", "required": ["owner"], "properties": {
                "owner": { "$ref": "#/components/schemas/NumberedOwner" }
              } },
              "ByName": { "type": "object", "required": ["owner"], "properties": {
                "owner": { "$ref": "#/components/schemas/NamedOwner" }
              } },
              "Boxed": { "type": "object", "required": ["value"], "properties": { "value": { "type": "integer" } } },
              "Wrapped": { "type": "object", "required": ["value"], "properties": { "value": { "type": "string" } } },
              "Assigned": { "type": "object", "required": ["assignee", "app"], "properties": {
                "assignee": { "type": "string" }, "app": { "type": "string" }
              } },
              "Unassigned": { "type": "object", "required": ["assignee", "app"], "properties": {
                "assignee": { "type": "string" }, "app": { "type": ["string", "null"] }
              } },
              "Carrier": { "type": ["object", "null"], "required": ["name"], "properties": {
                "name": { "type": ["string", "null"] }
              } },
              "Valid": { "type": "object", "required": ["carrier", "valid"], "properties": {
                "carrier": { "$ref": "#/components/schemas/Carrier" }, "valid": { "type": "boolean", "enum": [true] }
              } },
              "Invalid": { "type": "object", "required": ["valid"], "properties": {
                "carrier": { "type": ["string", "null"], "enum": [null] }, "valid": { "type": "boolean", "enum": [false] }
              } },
              "Ok": { "type": "object", "required": ["success"], "properties": {
                "success": { "type": "boolean", "enum": [true] }, "data": { "type": ["string", "null"] }
              } },
              "Err": { "type": "object", "required": ["success"], "properties": {
                "success": { "type": "boolean", "enum": [false] }, "error": { "type": "string" }
              } },
              "OkOrErr": $${union("Ok", "Err")},
              "V1": { "type": "object", "required": ["version"], "properties": {
                "version": { "type": "integer", "enum": [1] }, "name": { "type": "string" }
              } },
              "V2": { "type": "object", "required": ["version"], "properties": {
                "version": { "type": "integer", "enum": [2, 3] }, "title": { "type": "string" }
              } },
              "V1OrV2": $${union("V1", "V2")},
              "ValidOrInvalid": $${union("Valid", "Invalid")},
              "AssignedOrUnassigned": $${union("Assigned", "Unassigned")},
              "CountedOrLabelled": $${union("Counted", "Labelled")},
              "MaybeCountedOrLabelled": $${union("MaybeCounted", "Labelled")},
              "KnownOrCustom": $${union("Known", "Custom")},
              "WholeOrFraction": $${union("Whole", "Fraction")},
              "DetailedOrSimple": $${union("Detailed", "Simple")},
              "ByNumberOrByName": $${union("ByNumber", "ByName")},
              "BoxedOrWrapped": $${union("Boxed", "Wrapped")},
              "CountedOrLabelledOrAnything": { "oneOf": [
                { "$ref": "#/components/schemas/Counted" }, { "$ref": "#/components/schemas/Labelled" }, {}
              ] },
              "CountedsOrLabelleds": { "oneOf": [$${arrayOf("Counted")}, $${arrayOf("Labelled")}] }
            }
          }
        }
        """.trimIndent()
