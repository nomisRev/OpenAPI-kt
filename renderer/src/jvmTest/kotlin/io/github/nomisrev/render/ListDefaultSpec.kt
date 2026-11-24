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
 * - `/scalar`: a scalar `default` on an array (`issues/inline-enum-list-default-qualifier.md`, "Second finding";
 *   art19.com). OAS 3.0 says a default MUST conform to the type of its schema, so the document is wrong, and it is
 *   readable: the list of that one entry, with a warning. `sort` is an array of an enum, `tags` of strings.
 * - `/unreadable`: a list default with an entry that cannot be read as the type of the items
 *   (`issues/enum-default-not-in-enum.md`) is ignored whole, with a warning, as one with an entry that is no member of
 *   an enum is. `ids` (`[1, "x"]` for integers) and `flags` (`[true, "maybe"]`) had no default and no warning;
 *   `names` (`[null, "a"]` for strings that are not nullable) had the text `"null"`. `ok` keeps `[1, 2]`.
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
}

private val listDefaultWarnings = listOf(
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
        )}
      }
    }
    """.trimIndent()
