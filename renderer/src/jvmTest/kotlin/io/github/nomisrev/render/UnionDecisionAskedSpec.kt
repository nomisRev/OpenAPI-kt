package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.readText
import kotlin.test.assertEquals

/**
 * Slice 2 of `issues/design-union-admits-predicates.md`: where the decision of a union does not tell its cases apart,
 * or selects one from a part of the value among cases that read that part alike, the generated `deserialize` asks the
 * cases whether they admit the whole value (their `admitsX` checks), in a fixed order, and decodes the first that
 * does, once. No case is decoded to see whether it throws. `UnionDecisionAskedRuntimeTest` decodes them.
 *
 * - `Stage` (R1): `status` is `enum [a, b]` in one case and `enum [b, c]` in the other, and optional. The cases admit
 *   `b` and an object without it, so the analysis takes them to admit the same values: `c` was read as the first.
 * - `Problem` (R4): `errors` is an array of strings or of objects, and `note` a string or an integer. An empty `errors`
 *   decided the whole object, whatever `note` is. `Trouble` is the same cases the other way around: a value both
 *   read is the case it is written as, whatever the order (`"5"` is the string, `5` the integer).
 * - `Reading`: `p` is a nullable string or a nullable integer, and so is `q`: `null` in the one tells nothing.
 * - What was tried in turn (R5): `Rows` (arrays of arrays of an enum or of strings), `Lists` (references to arrays),
 *   `Event` (a `date-time` or any string in a property), `Chain` (cases that differ through a reference to
 *   themselves), `Deep` (cases that differ below the depth the analysis looks at), `Bag` (maps that also declare a
 *   property), `Precision` (a `float` or a `double`).
 * - `Stamp`: a `date-time`, a `uuid` or any string, by the parser of the format, which was a decode in a `try`.
 * `Asked` holds one of each next to any object, so that each union has a check of its own, which the runtime test
 * compares with its serializer.
 */
val unionDecisionAskedSpec by testSuite {
    renderSpec(unionDecisionAskedDocument, "client/union-decision-asked") { apiTree, config -> apiTree.render(config) }

    test("no generated code decodes a case to see whether it throws, and the helper that did is gone") {
        val root = Path.of("src/jvmTest/resources/kotlinTestData")
        val trying = Files.walk(root).use { files ->
            files.filter { it.extension == "kt" }
                .filter { file -> file.readText().lineSequence().any { "attemptDeserialize" in it || "catch (e: IllegalArgumentException)" in it } }
                .map { root.relativize(it).toString() }
                .sorted().toList()
        }
        assertEquals(emptyList(), trying)
    }

    test("the union error holds no errors of cases that were tried, and the helpers are not named after the helper that tried them") {
        val root = Path.of("src/jvmTest/resources/kotlinTestData")
        val stale = Files.walk(root).use { files ->
            files.filter { it.extension == "kt" }
                .filter { file -> file.fileName.toString() == "AttemptDeserialize.kt" || file.readText().lineSequence().any { "val errors: Map<KClass" in it } }
                .map { root.relativize(it).toString() }
                .sorted().toList()
        }
        assertEquals(emptyList(), stale)
    }
}

private val unionNames = listOf(
    "Stage", "Problem", "Trouble", "Reading", "Rows", "Lists", "Event", "Chain", "Deep", "Bag", "Precision", "Stamp",
)

private fun response(name: String): String = $$"""
    "/$${name.lowercase()}s": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "$ref": "#/components/schemas/$$name" } } } } } } }
    """.trimIndent()

private val asked = unionNames.joinToString(",\n") { name ->
    $$""""$${name.replaceFirstChar(Char::lowercase)}": { "$ref": "#/components/schemas/$$name" }"""
}

private fun nested(levels: Int, leaf: String): String =
    if (levels == 0) leaf else """{ "type": "object", "required": ["p"], "properties": { "p": ${nested(levels - 1, leaf)} } }"""

private val unionDecisionAskedDocument = $$"""
    {
      "openapi": "3.1.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": { $${(unionNames + listOf("Holder")).joinToString(",\n") { response(it) }} },
      "components": {
        "schemas": {
          "Holder": { "oneOf": [ { "$ref": "#/components/schemas/Asked" }, { "type": "object" } ] },
          "Asked": { "type": "object", "properties": { $$asked } },

          "Stage": { "oneOf": [ { "$ref": "#/components/schemas/Draft" }, { "$ref": "#/components/schemas/Final" } ] },
          "Draft": { "type": "object", "properties": { "status": { "type": "string", "enum": ["a", "b"] } } },
          "Final": { "type": "object", "properties": { "status": { "type": "string", "enum": ["b", "c"] } } },

          "Problem": { "oneOf": [ { "$ref": "#/components/schemas/Simple" }, { "$ref": "#/components/schemas/Detailed" } ] },
          "Simple": { "type": "object", "required": ["errors"], "properties": {
            "errors": { "type": "array", "items": { "type": "string" } }, "note": { "type": "string" } } },
          "Detailed": { "type": "object", "required": ["errors"], "properties": {
            "errors": { "type": "array", "items": { "$ref": "#/components/schemas/Cause" } }, "note": { "type": "integer" } } },
          "Trouble": { "oneOf": [ { "$ref": "#/components/schemas/Detailed" }, { "$ref": "#/components/schemas/Simple" } ] },
          "Cause": { "type": "object", "required": ["code"], "properties": { "code": { "type": "string" } } },

          "Reading": { "oneOf": [ { "$ref": "#/components/schemas/Text" }, { "$ref": "#/components/schemas/Count" } ] },
          "Text": { "type": "object", "required": ["p", "q"], "properties": {
            "p": { "type": ["string", "null"] }, "q": { "type": ["string", "null"] } } },
          "Count": { "type": "object", "required": ["p", "q"], "properties": {
            "p": { "type": ["integer", "null"] }, "q": { "type": ["integer", "null"] } } },

          "Color": { "type": "string", "enum": ["red", "green"] },
          "Rows": { "oneOf": [
            { "type": "array", "items": { "type": "array", "items": { "$ref": "#/components/schemas/Color" } } },
            { "type": "array", "items": { "type": "array", "items": { "type": "string" } } } ] },

          "Colors": { "type": "array", "items": { "$ref": "#/components/schemas/Color" } },
          "Names": { "type": "array", "items": { "type": "string" } },
          "Lists": { "oneOf": [ { "$ref": "#/components/schemas/Colors" }, { "$ref": "#/components/schemas/Names" } ] },

          "Event": { "oneOf": [ { "$ref": "#/components/schemas/Timed" }, { "$ref": "#/components/schemas/Labeled" } ] },
          "Timed": { "type": "object", "required": ["at"], "properties": { "at": { "type": "string", "format": "date-time" } } },
          "Labeled": { "type": "object", "required": ["at"], "properties": { "at": { "type": "string" } } },

          "Chain": { "oneOf": [ { "$ref": "#/components/schemas/Words" }, { "$ref": "#/components/schemas/Digits" } ] },
          "Words": { "type": "object", "required": ["name"], "properties": {
            "name": { "type": "string" }, "next": { "$ref": "#/components/schemas/Words" }, "word": { "type": "string" } } },
          "Digits": { "type": "object", "required": ["name"], "properties": {
            "name": { "type": "string" }, "next": { "$ref": "#/components/schemas/Digits" }, "digit": { "type": "integer" } } },

          "Deep": { "oneOf": [ { "$ref": "#/components/schemas/DeepA" }, { "$ref": "#/components/schemas/DeepB" } ] },
          "DeepA": $${nested(4, """{ "type": "object", "required": ["a"], "properties": { "a": { "type": "string" } } }""")},
          "DeepB": $${nested(4, """{ "type": "object", "required": ["b"], "properties": { "b": { "type": "string" } } }""")},

          "Bag": { "oneOf": [ { "$ref": "#/components/schemas/TextBag" }, { "$ref": "#/components/schemas/CountBag" } ] },
          "TextBag": { "type": "object", "properties": { "name": { "type": "string" } },
            "additionalProperties": { "type": "string" } },
          "CountBag": { "type": "object", "properties": { "name": { "type": "string" } },
            "additionalProperties": { "type": "integer" } },

          "Precision": { "oneOf": [ { "type": "number", "format": "float" }, { "type": "number", "format": "double" } ] },

          "Stamp": { "oneOf": [
            { "type": "string", "format": "date-time" }, { "type": "string", "format": "uuid" }, { "type": "string" } ] }
        }
      }
    }
    """.trimIndent()
