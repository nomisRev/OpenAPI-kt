package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * Slice 3 of `issues/design-union-admits-predicates.md`: a check of the decision that is no proof of its case is
 * followed by asking the cases whether they admit the whole value. `UnionDecisionFreeFormRuntimeTest` decodes them.
 *
 * - A free-form case (any JSON, any object, an array of any JSON) is taken exactly when no other case admits the
 *   value (R3): `Owner` (an object that is no `User` is any object, where it was `User`'s error), `Profile` (`{}` is
 *   the case whose properties are all optional, where it was any object), `Names` (an array of strings or of
 *   anything), `Parcel` (a tag next to any object).
 * - The presence of a key selects the case that is asked first, and is no proof of it (R6): `Shape` (with a `Json`
 *   that ignores unknown keys, an object with the keys of two cases is the one that admits it), `Figure` (the same
 *   next to any JSON).
 * `All` holds one of each next to any object, so that each union has a check of its own, which the runtime test
 * compares with its serializer.
 */
val unionDecisionFreeFormSpec by testSuite {
    renderSpec(unionDecisionFreeFormDocument, "client/union-decision-free-form") { apiTree, config -> apiTree.render(config) }
}

private val unionNames = listOf("Owner", "Profile", "Names", "Parcel", "Shape", "Figure")

private fun response(name: String): String = $$"""
    "/$${name.lowercase()}s": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "$ref": "#/components/schemas/$$name" } } } } } } }
    """.trimIndent()

private val all = unionNames.joinToString(",\n") { name ->
    $$""""$${name.replaceFirstChar(Char::lowercase)}": { "$ref": "#/components/schemas/$$name" }"""
}

private fun keyed(key: String): String =
    """{ "type": "object", "required": ["$key"], "properties": { "$key": { "type": "number" }, "label": { "type": "string" } } }"""

private val unionDecisionFreeFormDocument = $$"""
    {
      "openapi": "3.1.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": { $${(unionNames + listOf("Holder")).joinToString(",\n") { response(it) }} },
      "components": {
        "schemas": {
          "Holder": { "oneOf": [ { "$ref": "#/components/schemas/All" }, { "type": "object" } ] },
          "All": { "type": "object", "properties": { $$all } },

          "Owner": { "oneOf": [ { "$ref": "#/components/schemas/User" }, { "type": "object" } ] },
          "User": { "type": "object", "required": ["id"], "properties": {
            "id": { "type": "integer" }, "name": { "type": "string" } } },

          "Profile": { "anyOf": [ { "$ref": "#/components/schemas/Bio" }, { "type": "object" } ] },
          "Bio": { "type": "object", "properties": { "about": { "type": "string" }, "age": { "type": "integer" } } },

          "Names": { "oneOf": [
            { "type": "array", "items": { "type": "string" } }, { "type": "array", "items": {} } ] },

          "Crate": { "type": "object", "required": ["type"], "properties": {
            "type": { "type": "string", "enum": ["crate"] }, "label": { "type": "string" } } },
          "Parcel": { "oneOf": [ { "$ref": "#/components/schemas/Crate" }, { "type": "object" } ],
            "discriminator": { "propertyName": "type" } },

          "Circle": $${keyed("radius")},
          "Square": $${keyed("side")},
          "Triangle": $${keyed("base")},
          "Shape": { "oneOf": [
            { "$ref": "#/components/schemas/Circle" }, { "$ref": "#/components/schemas/Square" },
            { "$ref": "#/components/schemas/Triangle" } ] },
          "Figure": { "oneOf": [
            { "$ref": "#/components/schemas/Circle" }, { "$ref": "#/components/schemas/Square" }, {} ] }
        }
      }
    }
    """.trimIndent()
