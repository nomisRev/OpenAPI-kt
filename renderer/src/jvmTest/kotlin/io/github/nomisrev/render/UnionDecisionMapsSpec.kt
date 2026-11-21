package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * A structural union of maps is decided by the first value of the object
 * ([io.github.nomisrev.openapi.UnionDecision.ByFirstElement.ofMap]), as a union of arrays by the first element:
 * `issues/design-deterministic-union-deserializers.md`. `UnionDecisionMapsRuntimeTest` decodes and encodes them.
 *
 * - `LabelsOrCounts`: inline maps of strings or of integers.
 * - `PetsOrTags`: a map of objects or of strings.
 * - `CatsOrDogs`: maps of objects told apart by a required key.
 * - `ColorsOrNames`: a map of an enum or of strings: the enum values when every value is a member.
 * - `MaybeLabelsOrMaybeCounts`: nullable values, decided by the first value that is not `null`.
 * - `Variable` (influxdata.com): the property `values` is an object with optional properties in one case, an array
 *   in another and a map in a third. An object with a key of the first is its; any other object with a value the map.
 */
val unionDecisionMapsSpec by testSuite {
    renderSpec(
        unionDecisionMapsDocument,
        "client/union-decision-maps",
    ) { apiTree, config -> apiTree.render(config) }
}

private val unionNames =
    listOf("LabelsOrCounts", "PetsOrTags", "CatsOrDogs", "ColorsOrNames", "MaybeLabelsOrMaybeCounts", "Variable")

private val unionDecisionMapsPaths = unionNames.joinToString(",\n") { name ->
    $$"""
    "/$${name.replaceFirstChar(Char::lowercase)}s": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "$ref": "#/components/schemas/$$name" } } } } } } }
    """.trimIndent()
}

private fun mapOf(values: String): String = """{ "type": "object", "additionalProperties": $values }"""

private fun ref(name: String): String = $$"""{ "$ref": "#/components/schemas/$$name" }"""

private val unionDecisionMapsDocument = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            $$unionDecisionMapsPaths
          },
          "components": {
            "schemas": {
              "LabelsOrCounts": { "oneOf": [
                $${mapOf("""{ "type": "string" }""")}, $${mapOf("""{ "type": "integer" }""")}
              ] },
              "Pet": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } },
              "PetsOrTags": { "oneOf": [$${mapOf(ref("Pet"))}, $${mapOf("""{ "type": "string" }""")}] },
              "Cat": { "type": "object", "required": ["meows"], "properties": { "meows": { "type": "boolean" } } },
              "Dog": { "type": "object", "required": ["barks"], "properties": { "barks": { "type": "boolean" } } },
              "CatsOrDogs": { "oneOf": [$${mapOf(ref("Cat"))}, $${mapOf(ref("Dog"))}] },
              "Color": { "type": "string", "enum": ["red", "green"] },
              "ColorsOrNames": { "oneOf": [$${mapOf(ref("Color"))}, $${mapOf("""{ "type": "string" }""")}] },
              "MaybeLabelsOrMaybeCounts": { "oneOf": [
                $${mapOf("""{ "type": ["string", "null"] }""")}, $${mapOf("""{ "type": ["integer", "null"] }""")}
              ] },
              "QueryVariable": { "type": "object", "properties": { "values": { "type": "object", "properties": {
                "query": { "type": "string" }, "language": { "type": "string" } } } } },
              "ConstantVariable": { "type": "object", "properties": {
                "values": { "type": "array", "items": { "type": "string" } } } },
              "MapVariable": { "type": "object", "properties": { "values": $${mapOf("""{ "type": "string" }""")} } },
              "Variable": { "oneOf": [$${ref("QueryVariable")}, $${ref("ConstantVariable")}, $${ref("MapVariable")}] }
            }
          }
        }
        """.trimIndent()
