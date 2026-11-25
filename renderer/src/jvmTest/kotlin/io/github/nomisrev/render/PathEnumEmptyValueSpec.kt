package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.GenerationDiagnosticSeverity
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.PathSegment
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.generationDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The member `""` of the enum of a path parameter (`issues/path-parameter-enum-empty-value-empty-class-name.md`) is a
 * step like the other members, named `empty`, that requests the path with the empty segment. It was a class with the
 * empty name, and writing the files threw. `PathEnumEmptyValueRuntimeTest` sends the requests.
 *
 * - `/c/{kind}`: `enum ["", "B", "P"]` is `c.empty`, `c.b`, `c.p` (the reproducer).
 * - `/order/{type}/{search}`: a further segment below the empty one (brex.io), `order//{search}`.
 * - `/d/{kind}`: `enum ["", "empty"]`: the member `empty` keeps the name the document gives it, and the member `""`,
 *   whose name the generator gives, is numbered: `d.empty2`. `/e/{kind}`, `enum ["empty", ""]`, is the same.
 */
val pathEnumEmptyValueSpec by testSuite {
    renderSpec(
        pathEnumEmptyValueDocument,
        "client/path-enum-empty-value",
    ) { apiTree, config -> apiTree.render(config) }

    val config = RenderConfig(modelPackage = "test", apiPackage = "test", targets = setOf(KmpTarget.JVM))

    test("the step of the empty member is reported") {
        val result = OpenAPI.fromJson(pathEnumEmptyValueDocument).toApiTree().generateClientWithDiagnostics(config)
        val empty = "it is the member \"\" of the enum of the path parameter"
        val requested = "and requests the path with an empty segment there."
        val taken = "another path segment has this Kotlin name by what the document writes, which is kept; this " +
            "name is given by the generator, so it is numbered."
        assertEquals(
            listOf(
                "Path '/c/' is generated as 'empty' (class Empty): $empty 'kind', $requested",
                "Path '/order/' is generated as 'empty' (class Empty): $empty 'type', $requested",
                "Path '/d/' is generated as 'empty2' (class Empty2): $empty 'kind', $requested",
                "Path '/d/' is generated as 'empty2' (class Empty2): $taken",
                "Path '/e/' is generated as 'empty2' (class Empty2): $empty 'kind', $requested",
                "Path '/e/' is generated as 'empty2' (class Empty2): $taken",
            ).sorted(),
            result.diagnostics.map { it.message }.sorted(),
        )
        assertTrue(result.diagnostics.all { it.severity == GenerationDiagnosticSeverity.Warning })
    }

    test("a step without a name for its class or member is an error with the path, not a crash when files are written") {
        val tree = OpenAPI.fromJson(pathEnumEmptyValueDocument).toApiTree()
        // No document gives a step an empty name any more; a parameter node with the empty name still has none.
        val unnamed = tree.copy(
            children = tree.children.map { node ->
                node.copy(children = node.children.map { it.copy(segment = PathSegment.Parameter("", stringModel)) })
            },
        )
        val errors = unnamed.generationDiagnostics(config).filter { it.severity == GenerationDiagnosticSeverity.Error }
        assertTrue(errors.isNotEmpty())
        assertEquals(
            "Path '/c/{}' has no Kotlin name for its navigation member (class 'Path', member ''). Nothing can be " +
                "generated for it; report this path.",
            errors.first().message,
        )
    }
}

private val stringModel = io.github.nomisrev.openapi.Model.Primitive.String(
    default = null,
    description = null,
    constraint = null,
    isNullable = false,
    title = null,
)

private fun enumParameter(name: String, vararg values: String): String =
    """{ "in": "path", "name": "$name", "required": true,
          "schema": { "type": "string", "enum": [${values.joinToString { "\"$it\"" }}] } }"""

private val pathEnumEmptyValueDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/c/{kind}": { "get": {
          "parameters": [${enumParameter("kind", "", "B", "P")}],
          "responses": { "204": { "description": "ok" } } } },
        "/order/{type}/{search}": { "get": {
          "parameters": [
            ${enumParameter("type", "", "B")},
            { "in": "path", "name": "search", "required": true, "schema": { "type": "string" } }
          ],
          "responses": { "204": { "description": "ok" } } } },
        "/d/{kind}": { "get": {
          "parameters": [${enumParameter("kind", "", "empty")}],
          "responses": { "204": { "description": "ok" } } } },
        "/e/{kind}": { "get": {
          "parameters": [${enumParameter("kind", "empty", "")}],
          "responses": { "204": { "description": "ok" } } } }
      }
    }
    """.trimIndent()
