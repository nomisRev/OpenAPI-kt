package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * A union whose cases admit the same values ([io.github.nomisrev.openapi.UnionDecision.Ambiguous]) reads such a value
 * as one fixed case, without trying the others: slice 5 of `issues/design-deterministic-union-deserializers.md`.
 * `UnionDecisionAmbiguousRuntimeTest` decodes and encodes them.
 *
 * - `CircleOrRound`: identical shapes, the first declared case.
 * - `DetailedOrPlain`: `Detailed` is `Plain` plus an optional `detail`: an object with it is `Detailed`, one without
 *   it `Plain`, though `Detailed` is declared first.
 * - `UnassignedOrAssigned`: only `Unassigned` admits `null` for `app`: `null` is `Unassigned`, anything else
 *   `Assigned`, though `Unassigned` is declared first.
 * - `TextsOrNumbers`: maps of strings or of numbers. The analysis does not look at the values of a map, so these are
 *   still tried in turn.
 */
val unionDecisionAmbiguousSpec by testSuite {
    renderSpec(
        unionDecisionAmbiguousDocument,
        "client/union-decision-ambiguous",
    ) { apiTree, config -> apiTree.render(config) }
}

private val unionNames = listOf("CircleOrRound", "DetailedOrPlain", "UnassignedOrAssigned", "TextsOrNumbers")

private val unionDecisionAmbiguousPaths = unionNames.joinToString(",\n") { name ->
    $$"""
    "/$${name.replaceFirstChar(Char::lowercase)}s": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "$ref": "#/components/schemas/$$name" } } } } } } }
    """.trimIndent()
}

private fun union(vararg cases: String): String =
    cases.joinToString(", ", """{ "oneOf": [""", "] }") { $$"""{ "$ref": "#/components/schemas/$$it" }""" }

private val unionDecisionAmbiguousDocument = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            $$unionDecisionAmbiguousPaths
          },
          "components": {
            "schemas": {
              "Circle": { "type": "object", "required": ["radius"], "properties": { "radius": { "type": "integer" } } },
              "Round": { "type": "object", "required": ["radius"], "properties": { "radius": { "type": "integer" } } },
              "CircleOrRound": $${union("Circle", "Round")},
              "Detailed": { "type": "object", "required": ["message"], "properties": {
                "message": { "type": "string" }, "detail": { "type": "string" }
              } },
              "Plain": { "type": "object", "required": ["message"], "properties": { "message": { "type": "string" } } },
              "DetailedOrPlain": $${union("Detailed", "Plain")},
              "Unassigned": { "type": "object", "required": ["assignee", "app"], "properties": {
                "assignee": { "type": "string" }, "app": { "type": ["string", "null"] }
              } },
              "Assigned": { "type": "object", "required": ["assignee", "app"], "properties": {
                "assignee": { "type": "string" }, "app": { "type": "string" }
              } },
              "UnassignedOrAssigned": $${union("Unassigned", "Assigned")},
              "Texts": { "type": "object", "additionalProperties": { "type": "string" } },
              "Numbers": { "type": "object", "additionalProperties": { "type": "number" } },
              "TextsOrNumbers": $${union("Texts", "Numbers")}
            }
          }
        }
        """.trimIndent()
