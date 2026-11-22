package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.GenerationDiagnosticSeverity
import io.github.nomisrev.openapi.GenerationResult
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.renderWithDiagnostics
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val NO_PARAMETER_SERIALIZATION =
    "has no supported serialization for its type, location, `style` and `explode`"
private const val TAGS_PARAMETER = "parameter Tags (in query, style form, explode true) $NO_PARAMETER_SERIALIZATION"
private const val FILTER_PARAMETER = "parameter X-Filter (in header, style simple, explode false) $NO_PARAMETER_SERIALIZATION"
private const val FORM_BODY =
    "request body (application/x-www-form-urlencoded) contains form fields [Parameters] that have no supported form " +
        "serialization for their type and encoding (`style`, `explode`), and no alternative supported request body " +
        "variant exists"

/**
 * An operation the client cannot send as the document declares it is left out whole, and reported as a warning: the
 * other operations of the document are generated, and the class of the client lists what is missing.
 * `OperationsNotGeneratedRuntimeTest` calls the operations that are generated.
 *
 * - `GET /tags`: a query parameter that is an exploded `form` array of objects. `POST /tags` is generated.
 * - `POST /forms`: a form body, the only body, with a field that is an array of objects. `/forms` has no other
 *   operation, so there is no class and no property for it.
 * - `GET /archive/items`: such a query parameter and a header that is an object with an array property: one warning
 *   with both reasons. Neither `/archive` nor `/archive/items` leads anywhere, so neither is generated.
 * - `GET /pets/{id}/labels`: such a query parameter. `GET /pets` and `GET /pets/{id}` are generated, without a step to
 *   `labels`.
 */
val operationsNotGeneratedSpec by testSuite {
    renderSpec(operationsNotGeneratedDocument, "client/operations-not-generated") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun result(): GenerationResult =
        OpenAPI.fromJson(operationsNotGeneratedDocument).toApiTree().renderWithDiagnostics(config)

    fun GenerationResult.code(name: String): String = files.single { it.name == name }.toString()

    /** The code of every file without the lines of a KDoc, which names the operations that are not generated. */
    fun GenerationResult.codeWithoutKdoc(): String =
        files.joinToString("\n") { it.toString() }.lines()
            .filterNot { it.trimStart().startsWith("/**") || it.trimStart().startsWith("*") }
            .joinToString("\n")

    test("an operation that cannot be sent is a warning that says what is not generated and why") {
        val diagnostics = result().diagnostics
        assertEquals(
            setOf(
                "GET /tags is not generated: $TAGS_PARAMETER.",
                "POST /forms is not generated: $FORM_BODY.",
                "GET /archive/items is not generated: $TAGS_PARAMETER; $FILTER_PARAMETER.",
                "GET /pets/{id}/labels is not generated: $TAGS_PARAMETER.",
            ),
            diagnostics.map { it.message }.toSet(),
        )
        assertEquals(4, diagnostics.size, "one warning for each operation: $diagnostics")
        assertTrue(diagnostics.all { it.severity == GenerationDiagnosticSeverity.Warning }, diagnostics.toString())
        assertContains(
            diagnostics.map { it.message },
            "GET /tags is not generated: parameter Tags (in query, style form, explode true) has no supported " +
                "serialization for its type, location, `style` and `explode`.",
        )
    }

    test("render does not throw, and generates the other operations") {
        val files = OpenAPI.fromJson(operationsNotGeneratedDocument).toApiTree().render(config)
        assertEquals(
            setOf("Api", "Pets", "Tags", "Tag"),
            files.map { it.name }.toSet(),
        )
        assertEquals(files.map { it.toString() }, result().files.map { it.toString() })
    }

    test("the class of the client lists the operations that are not generated") {
        val api = result().code("Api")
        assertContains(
            api,
            """
            |/**
            | * Operations of the document that are not generated, with the reason:
            | * - GET /tags: $TAGS_PARAMETER.
            | * - POST /forms: ${FORM_BODY.replace("[Parameters]", "\\[Parameters\\]")}.
            | * - GET /archive/items: $TAGS_PARAMETER; $FILTER_PARAMETER.
            | * - GET /pets/{id}/labels: $TAGS_PARAMETER.
            | */
            |public class Api
            """.trimMargin(),
        )
    }

    test("an operation that is not generated does not exist, and the other operation of its path does") {
        val tags = result().code("Tags")
        assertContains(tags, "public val post: Post")
        assertContains(tags, "public class Post")
        assertFalse("val `get`" in tags || "val get" in tags || "class Get" in tags, tags)
        assertFalse("Tags: List" in tags || "tags: List" in tags, tags)
    }

    test("a path that leads to no operation has no class and no property") {
        val result = result()
        val code = result.codeWithoutKdoc()
        listOf("forms", "archive", "labels", "\"Parameters\"", "X-Filter").forEach { name ->
            assertFalse(code.contains(name, ignoreCase = true), "'$name' is generated:\n$code")
        }
        val api = result.code("Api")
        assertContains(api, "public val pets: Pets")
        assertContains(api, "public val tags: Tags")
        assertEquals(2, api.split("  public val ").size - 1, "the client has the properties of two paths:\n$api")
    }

    test("a document without such an operation has no KDoc on the class of the client") {
        val fine = """
            { "openapi": "3.0.3", "info": { "title": "Api", "version": "1" },
              "paths": { "/pets": { "get": { "responses": { "204": { "description": "ok" } } } } } }
        """.trimIndent()
        val result = OpenAPI.fromJson(fine).toApiTree().renderWithDiagnostics(config)
        assertEquals(emptyList(), result.diagnostics)
        assertFalse("/**" in result.code("Api"), result.code("Api"))
    }
}

private const val TAGS_QUERY =
    """{ "name": "Tags", "in": "query", "required": true,
         "schema": { "type": "array", "items": { "${'$'}ref": "#/components/schemas/Tag" } } }"""

internal val operationsNotGeneratedDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/tags": {
          "get": {
            "parameters": [$TAGS_QUERY],
            "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": { "type": "string" } } } } }
          },
          "post": {
            "requestBody": { "required": true, "content": {
              "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Tag" } } } },
            "responses": { "204": { "description": "ok" } }
          }
        },
        "/forms": { "post": {
          "requestBody": { "required": true, "content": {
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["Parameters"], "properties": {
              "Parameters": { "type": "array", "items": { "${'$'}ref": "#/components/schemas/Tag" } },
              "name": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/archive/items": { "get": {
          "parameters": [
            $TAGS_QUERY,
            { "name": "X-Filter", "in": "header",
              "schema": { "type": "object", "properties": { "ids": { "type": "array", "items": { "type": "string" } } } } }
          ],
          "responses": { "204": { "description": "ok" } }
        } },
        "/pets": { "get": {
          "parameters": [{ "name": "limit", "in": "query", "schema": { "type": "integer", "format": "int32" } }],
          "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": {
            "type": "array", "items": { "type": "string" } } } } } }
        } },
        "/pets/{id}": { "get": {
          "parameters": [{ "name": "id", "in": "path", "required": true, "schema": { "type": "string" } }],
          "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": { "type": "string" } } } } }
        } },
        "/pets/{id}/labels": { "get": {
          "parameters": [
            { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } },
            $TAGS_QUERY
          ],
          "responses": { "204": { "description": "ok" } }
        } }
      },
      "components": { "schemas": {
        "Tag": { "type": "object", "required": ["Key"], "properties": {
          "Key": { "type": "string" }, "Value": { "type": "string" } } }
      } }
    }
    """.trimIndent()
