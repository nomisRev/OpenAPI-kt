package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.GenerationDiagnosticSeverity
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The `default` of an array parameter that the document should not have written as it did, and what the generator
 * reads from it. `ListDefaultRuntimeTest` sends the requests.
 *
 * Optional query parameters are omitted when unset. Their schemas are still checked for unreadable
 * defaults, including invalid dates, unknown enum members and null entries in a non-nullable list.
 * Required model properties in Schedule and Plan exercise the corresponding Kotlin default literals.
 */
val listDefaultSpec by testSuite {
    renderSpec(listDefaultDocument, "client/list-default") { apiTree, config -> apiTree.render(config) }

    test("a list default that is not read as it is written is reported") {
        val result = OpenAPI.fromJson(listDefaultDocument).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test", apiPackage = "test", targets = setOf(KmpTarget.JVM))
        )
        assertEquals(listDefaultWarnings.sorted(), result.diagnostics.map { it.message }.sorted())
        assertTrue(result.diagnostics.all { it.severity == GenerationDiagnosticSeverity.Warning })
    }

    test("a null entry of a list default is an entry of a nullable enum in the OpenAPI 3.1 spelling") {
        val result = OpenAPI.fromJson(
            """
            { "openapi": "3.1.0", "info": { "title": "Api", "version": "0.0.1" },
              "paths": { "/nullable": { "get": { "parameters": [
                ${query("active", """{ "type": "array", "default": [null, "start"], "items": { "type": ["string", "null"], "enum": ["start", "stop", null] } }""")},
                ${query("typed", """{ "type": "array", "default": ["stop", null], "items": { "type": ["string", "null"], "enum": ["start", "stop"] } }""")}
              ], "responses": { "204": { "description": "ok" } } } } } }
            """.trimIndent()
        ).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test", apiPackage = "test", targets = setOf(KmpTarget.JVM))
        )
        val code = result.files.joinToString("\n") { it.toString() }
        assertTrue("active: List<Active?>? = null" in code, code)
        assertTrue("typed: List<Typed?>? = null" in code, code)
        assertTrue(result.diagnostics.none { "Default value" in it.message }, result.diagnostics.toString())
    }
}

private val listDefaultWarnings = listOf(
    "Default value [\"2021-02-29\"] at GET /items.RouteParam(name=leap) is ignored: its entry \"2021-02-29\" cannot be " +
        "read as the type of its items, date.",
    "Default value [\"2021-02-29\"] at Plan.leap is ignored: its entry \"2021-02-29\" cannot be read as the type of its " +
        "items, date.",
    "Default value [{\"name\":\"Rex\"}] at Plan.pets is ignored: no default is generated for a list of objects.",
    "Default value [{\"x\":1}] at Plan.points is ignored: no default is generated for a list of objects.",
    "Default value {\"x\":1} at Plan.single is not an array, which the schema declares, and is ignored: no default is " +
        "generated for a list of objects.",

    "Default value [null,\"start\"] at GET /nullable.RouteParam(name=strict) is ignored: its entry null is not a " +
        "member of the enum [\"start\", \"stop\"].",
    "GET /nullable parameter active: items are nullable, but a null item has no defined serialization in a query; " +
        "null items are left out of the request.",
    "GET /nullable parameter labels: items are nullable, but a null item has no defined serialization in a query; " +
        "null items are left out of the request.",
    "Default value [1,\"x\"] at GET /unreadable.RouteParam(name=ids) is ignored: its entry \"x\" cannot be read as " +
        "the type of its items, integer.",
    "Default value [true,\"maybe\"] at GET /unreadable.RouteParam(name=flags) is ignored: its entry \"maybe\" cannot " +
        "be read as the type of its items, boolean.",
    "Default value [null,\"a\"] at GET /unreadable.RouteParam(name=names) is ignored: its entry null cannot be read " +
        "as the type of its items, string.",
    "Default value \"created_at\" at GET /scalar.RouteParam(name=sort) is not an array, which the schema declares: " +
        "it is read as the list of that one entry, [\"created_at\"].",
    "Default value \"new\" at GET /scalar.RouteParam(name=tags) is not an array, which the schema declares: " +
        "it is read as the list of that one entry, [\"new\"].",
)

private fun query(name: String, schema: String): String = """{ "in": "query", "name": "$name", "schema": $schema }"""

private fun get(vararg parameters: String): String =
    """{ "get": { "parameters": [${parameters.joinToString()}], "responses": { "204": { "description": "ok" } } } }"""

private const val Point = """{ "type": "object", "properties": { "x": { "type": "integer" } } }"""

/** The array schemas of `/items` and of `Plan`, by the name of the parameter and the property. */
private val itemDefaults: Map<String, String> = mapOf(
    "days" to """{ "type": "array", "default": ["2020-01-31"], "items": { "type": "string", "format": "date" } }""",
    "moments" to """{ "type": "array", "default": ["2020-01-31T10:00:00Z"], "items": { "type": "string", "format": "date-time" } }""",
    "ids" to """{ "type": "array", "default": ["123e4567-e89b-12d3-a456-426614174000"], "items": { "type": "string", "format": "uuid" } }""",
    "states" to """{ "type": "array", "default": ["off"], "items": { "${'$'}ref": "#/components/schemas/State" } }""",
    "none" to """{ "type": "array", "default": [], "items": $Point }""",
    "pets" to """{ "type": "array", "default": [{ "name": "Rex" }], "items": { "${'$'}ref": "#/components/schemas/Pet" } }""",
    "points" to """{ "type": "array", "default": [{ "x": 1 }], "items": $Point }""",
    "leap" to """{ "type": "array", "default": ["2021-02-29"], "items": { "type": "string", "format": "date" } }""",
    "single" to """{ "type": "array", "default": { "x": 1 }, "items": $Point }""",
)

/** Those of [itemDefaults] that a query can send: a list of objects has no serialization there. */
private val queryItemDefaults = setOf("days", "moments", "ids", "states", "leap")

private val listDefaultDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/scalar": ${get(
            query("sort", """{ "type": "array", "default": "created_at", "items": { "type": "string", "enum": ["created_at", "id"] } }"""),
            query("tags", """{ "type": "array", "default": "new", "items": { "type": "string" } }"""),
        )},
        "/unreadable": ${get(
            query("ids", """{ "type": "array", "default": [1, "x"], "items": { "type": "integer" } }"""),
            query("flags", """{ "type": "array", "default": [true, "maybe"], "items": { "type": "boolean" } }"""),
            query("names", """{ "type": "array", "default": [null, "a"], "items": { "type": "string" } }"""),
            query("ok", """{ "type": "array", "default": [1, 2], "items": { "type": "integer" } }"""),
        )},
        "/items": {
          "get": { "parameters": [${itemDefaults.entries.filter { it.key in queryItemDefaults }.joinToString { [name, schema] -> query(name, schema) }}],
            "responses": { "204": { "description": "ok" } } },
          "post": {
            "requestBody": { "required": true, "content": { "application/json": { "schema": {
              "${'$'}ref": "#/components/schemas/Plan" } } } },
            "responses": { "204": { "description": "ok" } } }
        },
        "/nullable": {
          "get": { "parameters": [
              ${query("active", """{ "type": "array", "default": [null, "start"], "items": { "type": "string", "enum": ["start", "stop"], "nullable": true } }""")},
              ${query("strict", """{ "type": "array", "default": [null, "start"], "items": { "type": "string", "enum": ["start", "stop"] } }""")},
              ${query("labels", """{ "type": "array", "default": [null, "a"], "items": { "type": "string", "nullable": true } }""")}
            ],
            "responses": { "204": { "description": "ok" } } },
          "post": {
            "requestBody": { "required": true, "content": { "application/json": { "schema": {
              "${'$'}ref": "#/components/schemas/Schedule" } } } },
            "responses": { "204": { "description": "ok" } } }
        }
      },
      "components": { "schemas": {
        "State": { "type": "string", "enum": ["on", "off"] },
        "Pet": { "type": "object", "properties": { "name": { "type": "string" } } },
        "Plan": { "type": "object", "required": [${itemDefaults.keys.joinToString { "\"$it\"" }}], "properties": {
          ${itemDefaults.entries.joinToString { [name, schema] -> "\"$name\": $schema" }} } },
        "Schedule": {
        "type": "object",
        "required": ["active"],
        "properties": {
          "active": { "type": "array", "default": [null, "start"],
            "items": { "type": "string", "enum": ["start", "stop"], "nullable": true } },
          "name": { "type": "string" }
        } } }
      }
    }
    """.trimIndent()
