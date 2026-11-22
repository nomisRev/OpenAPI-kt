package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals

/**
 * The decision of a union whose cases are `$ref`s that are JSON Pointers to types another place declares: such a
 * reference was not resolved by the analysis, which read it as a case that admits any value. The case was the
 * fallback of the others, selected by `else ->` without being asked, and two of them were not told apart. Each is now
 * decided as the type declared at its place (`issues/ref-json-pointer-not-resolved.md`).
 *
 * - `apart`: a type inside a component schema, a definition of one and the body of a response, told apart by a key.
 * - `optional`: a type whose properties are all optional, next to `{ "other": ... }`.
 * - `kinds`: an object and an enum that component schemas declare inside, next to an integer.
 * - `tags`: two types with a property of one value each, next to a string.
 *
 * `UnionDecisionPointerReferenceRuntimeTest` decodes values of each case, and values of none.
 */
val unionDecisionPointerReferenceSpec by testSuite {
    renderSpec(unionDecisionPointerReferenceDocument, "client/union-decision-pointer-reference") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    /** The `deserialize` of each union of the document, by the name of its pick. */
    suspend fun deserializers(): Map<String, String> {
        val code = OpenAPI.fromJson(unionDecisionPointerReferenceDocument).toApiTree().render(config)
            .joinToString("\n") { it.toString() }
        return Regex("""__client\.get\("pick/(\w+)"\)""").findAll(code).associate { match ->
            val from = code.indexOf("override fun deserialize", match.range.last)
            match.groupValues[1] to code.substring(from, code.indexOf("override fun serialize", from))
        }
    }

    test("no case that is a pointer reference is the fallback of its union") {
        val deserializers = deserializers()
        assertEquals(setOf("apart", "optional", "kinds", "tags"), deserializers.keys)
        // A fallback is read without a check, after every other: `else -> Case...(json.decodeCase(`.
        val fallbacks = deserializers.mapValues { [_, code] ->
            Regex("""else -> (\w+)\(json\.decodeCase""").findAll(code).map { it.groupValues[1] }.toSet()
        }
        assertEquals(
            mapOf("apart" to emptySet(), "optional" to setOf("CasePrefs"), "kinds" to emptySet(), "tags" to emptySet()),
            fallbacks,
        )
    }

    test("the keys, the kind and the tags of the target of a pointer reference decide") {
        val deserializers = deserializers()
        listOf("\"street\" in value", "\"city\" in value", "\"title\" in value").forEach {
            assertContains(deserializers.getValue("apart"), it)
        }
        assertContains(deserializers.getValue("kinds"), "is JsonObject ->")
        assertContains(deserializers.getValue("tags"), "\"cat\" ->")
        assertContains(deserializers.getValue("tags"), "\"dog\" ->")
    }
}

private fun ref(pointer: String): String = """{ "${'$'}ref": "$pointer" }"""

private fun json(schema: String): String =
    """{ "description": "ok", "content": { "application/json": { "schema": $schema } } }"""

private fun tagged(tag: String): String =
    """{ "type": "object", "required": ["type"], "properties": { "type": { "type": "string", "enum": ["$tag"] }, "name": { "type": "string" } } }"""

private fun pick(name: String, vararg cases: String): String =
    """"/pick/$name": { "get": { "responses": { "200": ${json("""{ "oneOf": [ ${cases.joinToString()} ] }""")} } } }"""

private const val User = "#/components/schemas/User/properties"

private val Address = ref("$User/address")

private val City = ref("#/components/schemas/Customer/definitions/city")

private val Project = ref("#/paths/~1projects/get/responses/200/content/application~1json/schema")

internal val unionDecisionPointerReferenceDocument = """
    {
      "openapi": "3.1.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/users": { "get": { "responses": { "200": ${json(ref("#/components/schemas/User"))} } } },
        "/customers": { "get": { "responses": { "200": ${json(ref("#/components/schemas/Customer"))} } } },
        "/projects": { "get": { "responses": { "200": ${json("""{ "type": "object", "required": ["title"], "properties": {
          "title": { "type": "string" } } }""")} } } },
        ${pick("apart", Address, City, Project)},
        ${pick("optional", ref("$User/prefs"), """{ "type": "object", "required": ["other"], "properties": { "other": { "type": "string" } } }""")},
        ${pick("kinds", Address, ref("$User/status"), """{ "type": "integer" }""")},
        ${pick("tags", ref("$User/cat"), ref("$User/dog"), """{ "type": "string" }""")}
      },
      "components": { "schemas": {
        "User": { "type": "object", "required": ["id"], "properties": {
          "id": { "type": "string" },
          "address": { "type": "object", "required": ["street"], "properties": { "street": { "type": "string" }, "zip": { "type": "string" } } },
          "prefs": { "type": "object", "properties": { "theme": { "type": "string" } } },
          "cat": ${tagged("cat")},
          "dog": ${tagged("dog")},
          "status": { "type": "string", "enum": ["on", "off"] }
        } },
        "Customer": { "type": "object", "required": ["id"],
          "properties": { "id": { "type": "string" }, "home": $City },
          "definitions": { "city": { "type": "object", "required": ["city"], "properties": { "city": { "type": "string" } } } }
        }
      } }
    }
""".trimIndent()
