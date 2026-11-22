package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * A union with a discriminator whose tags do not each select one case
 * ([io.github.nomisrev.openapi.UnionDispatch.TaggedCustom]) is decided by its decision too: slice 5 of
 * `issues/design-deterministic-union-deserializers.md`. `UnionDecisionTaggedRuntimeTest` decodes and encodes them.
 *
 * - `Node`: the tag `node` is the tag of two cases, which a required key tells apart.
 * - `Message`: one tag for both cases, which the enum of another property tells apart.
 * - `Pet`: one case has a tag, the two inline others have none (a reference without one has its schema name) and are
 *   told apart by a key, for any value no tag selects.
 * - `Event`: two cases with one tag and the same shape: the first declared.
 * - `Grade`: the tag is an integer.
 * - `Run`: one case does not require the tag (GitHub's check runs): an object without it is that case.
 * - `Cargo`: one case has a tag and one inline case has none: a tag no case has is no case, as an object the case
 *   without a tag does not admit is.
 * - `Slot`: a tag spelled `null`, which is the string `"null"` and not the JSON `null`.
 * - `FelineOrCanine`: no discriminator of its own, but its cases are the subtypes of one discriminated base: by the
 *   tag of the base, not by the optional keys of each (`issues/review-allof-oneof-anyof-2026-11-21.md`, 6).
 */
val unionDecisionTaggedSpec by testSuite {
    renderSpec(
        unionDecisionTaggedDocument,
        "client/union-decision-tagged",
    ) { apiTree, config -> apiTree.render(config) }
}

private val unionNames = listOf("Node", "Message", "Pet", "Event", "Grade", "Run", "FelineOrCanine", "Slot", "Cargo")

private val unionDecisionTaggedPaths = unionNames.joinToString(",\n") { name ->
    $$"""
    "/$${name.replaceFirstChar(Char::lowercase)}s": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "$ref": "#/components/schemas/$$name" } } } } } } }
    """.trimIndent()
}

private fun union(keyword: String, property: String, vararg cases: String): String =
    cases.joinToString(", ", """{ "$keyword": [""", """], "discriminator": { "propertyName": "$property" } }""") {
        $$"""{ "$ref": "#/components/schemas/$$it" }"""
    }

private fun tagged(tags: String, required: String, properties: String): String =
    """{ "type": "object", "required": ["type"$required], "properties": {
         "type": { "type": "string", "enum": [$tags] }$properties } }"""

private val unionDecisionTaggedDocument = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            $$unionDecisionTaggedPaths
          },
          "components": {
            "schemas": {
              "Remote": $${tagged(""""node", "remote"""", """, "remoteId"""", """, "remoteId": { "type": "string" }""")},
              "Local": $${tagged(""""node", "local"""", """, "path"""", """, "path": { "type": "string" }""")},
              "Leaf": $${tagged(""""leaf"""", """, "name"""", """, "name": { "type": "string" }""")},
              "Node": $${union("anyOf", "type", "Remote", "Local", "Leaf")},
              "Vacant": $${tagged(""""null", "vacant"""", """, "since"""", """, "since": { "type": "string" }""")},
              "Unset": $${tagged(""""null", "unset"""", """, "reason"""", """, "reason": { "type": "string" }""")},
              "Slot": $${union("anyOf", "type", "Vacant", "Unset")},
              "InputMessage": $${tagged(""""message"""", """, "role", "content"""", """,
                "role": { "type": "string", "enum": ["user"] }, "content": { "type": "string" }""")},
              "OutputMessage": $${tagged(""""message"""", """, "role", "content"""", """,
                "role": { "type": "string", "enum": ["assistant"] }, "content": { "type": "string" },
                "phase": { "type": "string" }""")},
              "Message": $${union("oneOf", "type", "InputMessage", "OutputMessage")},
              "Cat": $${tagged(""""cat"""", "", """, "name": { "type": "string" }""")},
              "Pet": { "oneOf": [
                { "$ref": "#/components/schemas/Cat" },
                { "type": "object", "required": ["barks"], "properties": { "barks": { "type": "boolean" } } },
                { "type": "object", "required": ["sings"], "properties": { "sings": { "type": "boolean" } } }
              ], "discriminator": { "propertyName": "type" } },
              "Crate": $${tagged(""""crate"""", "", """, "label": { "type": "string" }""")},
              "Cargo": { "oneOf": [
                { "$ref": "#/components/schemas/Crate" },
                { "type": "object", "required": ["weight"], "properties": { "weight": { "type": "number" } } }
              ], "discriminator": { "propertyName": "type" } },
              "Sent": $${tagged(""""message"""", "", """, "text": { "type": "string" }""")},
              "Received": $${tagged(""""message"""", "", """, "text": { "type": "string" }""")},
              "Note": $${tagged(""""note"""", "", """, "text": { "type": "string" }""")},
              "Event": $${union("oneOf", "type", "Sent", "Received", "Note")},
              "Low": { "type": "object", "required": ["level"], "properties": {
                "level": { "type": "integer", "enum": [1, 2] }, "why": { "type": "string" } } },
              "High": { "type": "object", "required": ["level"], "properties": {
                "level": { "type": "integer", "enum": [3] }, "who": { "type": "string" } } },
              "Grade": $${union("oneOf", "level", "Low", "High")},
              "Completed": { "type": "object", "required": ["status", "conclusion"], "properties": {
                "status": { "type": "string", "enum": ["completed"] }, "conclusion": { "type": "string" } } },
              "Pending": { "type": "object", "properties": {
                "status": { "type": "string", "enum": ["queued", "in_progress"] }, "conclusion": { "type": "string" } } },
              "Run": $${union("oneOf", "status", "Completed", "Pending")},
              "Animal": { "type": "object", "required": ["species"],
                "properties": { "species": { "type": "string" }, "name": { "type": "string" } },
                "discriminator": { "propertyName": "species", "mapping": {
                  "feline": "#/components/schemas/Feline", "canine": "#/components/schemas/Canine" } } },
              "Feline": { "allOf": [{ "$ref": "#/components/schemas/Animal" },
                { "type": "object", "properties": { "meows": { "type": "boolean" } } }] },
              "Canine": { "allOf": [{ "$ref": "#/components/schemas/Animal" },
                { "type": "object", "properties": { "barks": { "type": "boolean" } } }] },
              "FelineOrCanine": { "oneOf": [
                { "$ref": "#/components/schemas/Feline" }, { "$ref": "#/components/schemas/Canine" }
              ] }
            }
          }
        }
        """.trimIndent()
