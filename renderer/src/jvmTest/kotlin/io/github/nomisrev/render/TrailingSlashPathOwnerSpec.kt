package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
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

/**
 * A type an operation declares is referred to by the class it is declared in, also when the classes of the path are
 * not the segments of the path as written (`issues/route-inline-type-owner-class-mismatch.md`). A path that ends in a
 * slash (`/company/`) has an empty last segment, which is a class of its own, `Slash`, only next to the same path
 * without it; the path `/` has no class at all, its operations are those of the client.
 * `TrailingSlashPathOwnerRuntimeTest` sends the requests.
 *
 * - `POST /company/`: an inline body with two media types, the type of the argument `body`: `Company.Post.Body`.
 * - `POST /creditors/`: a form body with an inline enum, the type of an argument: `Creditors.Post.Body.Kind`.
 * - `POST /orders` and `POST /orders/`: the control, the slash is the class `Orders.Slash`, which declares its types.
 * - `POST /`: an inline body with two media types on the client itself: `Api.Post.Body`.
 */
val trailingSlashPathOwnerSpec by testSuite {
    renderSpec(trailingSlashPathOwnerDocument, "client/trailing-slash-path-owner") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun result(): GenerationResult =
        OpenAPI.fromJson(trailingSlashPathOwnerDocument).toApiTree().renderWithDiagnostics(config)

    fun GenerationResult.code(name: String): String = files.single { it.name == name }.toString()

    test("a body with two media types of a path that ends in a slash is referred to where it is declared") {
        val code = result().code("Company")
        // The class the reference names is the class of the operation, so the reference is written from where it stands.
        assertContains(code, "fun json(body: Body? = null)")
        assertContains(code, "fun xml(body: Body? = null)")
        assertFalse("Slash" in code, code)
    }

    test("a form field of a path that ends in a slash is referred to where it is declared") {
        val code = result().code("Creditors")
        assertContains(code, "invoke(kind: Body.Kind? = null)")
        assertFalse("Slash" in code, code)
    }

    test("next to the same path without the slash, the slash is a class and declares its types") {
        val result = result()
        val code = result.code("Orders")
        assertContains(code, "public val slash: Slash = Slash(__client)")
        assertContains(code, "public class Slash internal constructor(")
        // Both operations take the `Body` of their own class.
        assertEquals(2, Regex("""fun json\(body: Body\? = null\)""").findAll(code).count(), code)
        assertEquals(2, Regex("""fun xml\(body: Body\? = null\)""").findAll(code).count(), code)
        assertEquals(2, Regex("""public data class Body\(""").findAll(code).count(), code)
        assertEquals(emptyList(), result.diagnostics)
    }

    test("a body with two media types of the path '/' is referred to in the class of the client") {
        val result = result()
        val code = result.code("Api")
        assertContains(code, "fun json(body: Body? = null)")
        assertContains(code, "fun xml(body: Body? = null)")
        result.files.forEach { file -> assertFalse("Root" in file.toString(), file.toString()) }
    }
}

internal val trailingSlashPathOwnerDocument = $$"""
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/company/": { "post": {
          "requestBody": { "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/creditors/": { "post": {
          "requestBody": { "content": { "application/x-www-form-urlencoded": { "schema": {
            "type": "object", "properties": { "kind": { "type": "string", "enum": ["a", "b"] } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/orders": { "post": {
          "requestBody": { "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/orders/": { "post": {
          "requestBody": { "content": {
            "application/json": { "schema": { "type": "object", "properties": { "b": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "b": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/": { "post": {
          "requestBody": { "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } }
      }
    }
    """.trimIndent()
