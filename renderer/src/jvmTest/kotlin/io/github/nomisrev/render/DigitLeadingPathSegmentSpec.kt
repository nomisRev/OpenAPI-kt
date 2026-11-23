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
import kotlin.test.assertTrue

/**
 * A path segment that starts with a digit (`/2010-04-01/Accounts`, `issues/route-inline-type-owner-class-mismatch.md`)
 * is a class with one name, `_20100401`, where it is declared and wherever a type of one of its operations is referred
 * to; it is also the name of its member in the client, `api._20100401`. Below another step (`/plain/2/Items`) the
 * class is nested in the class of its parent, which has the member `_2`: there it keeps the name `` `2` ``, and is
 * referred to by it. `DigitLeadingPathSegmentRuntimeTest` sends the requests.
 *
 * - `POST /2010-04-01/Apps`: a form body with an inline enum, the type of an argument (one media type).
 * - `POST /2010-04-01/Accounts`: an inline body with two media types, the type of the argument `body`.
 * - `POST /2010-04-01/Accounts/{sid}/Calls`: the same as `Apps`, below a nested path.
 * - `POST /plain/2/Items`: a form body with an inline enum below a segment that starts with a digit and is not first.
 * - `POST /plain/Accounts`: the control, a segment that starts with a letter.
 */
val digitLeadingPathSegmentSpec by testSuite {
    renderSpec(digitLeadingPathSegmentDocument, "client/digit-leading-path-segment") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun result(): GenerationResult =
        OpenAPI.fromJson(digitLeadingPathSegmentDocument).toApiTree().renderWithDiagnostics(config)

    fun GenerationResult.code(name: String): String = files.single { it.name == name }.toString()

    test("the class of the segment is declared with the name its member and its references have") {
        val result = result()
        assertTrue(result.files.any { it.name == "_20100401" }, result.files.map { it.name }.toString())
        val code = result.code("_20100401")
        assertContains(code, "public class _20100401 internal constructor(")
        assertContains(result.code("Api"), "public val _20100401: _20100401 = _20100401(__client)")
        result.files.forEach { file -> assertFalse("`20100401`" in file.toString(), file.toString()) }
    }

    test("a type of an operation below the segment is referred to through the declared class") {
        val code = result().code("_20100401")
        // The class the reference names is the class of the file, so the reference is written from where it stands.
        // One media type: a form field.
        assertContains(code, "invoke(method: Body.Method? = null)")
        // Two media types: the body.
        assertContains(code, "fun json(body: Body)")
        assertContains(code, "fun xml(body: Body)")
        // A nested path.
        assertContains(code, "invoke(status: Body.Status? = null)")
        assertFalse("_20100401." in code, code)
    }

    test("below another step the class keeps its name, which the member of its parent does not have") {
        val code = result().code("Plain")
        // `Plain` has the member `_2`, and cannot have a nested class of that name as well.
        assertContains(code, "public val _2: `2` = `2`(__client)")
        assertContains(code, "public class `2` internal constructor(")
        assertContains(code, "invoke(kind: Body.Kind? = null)")
        assertFalse("_2." in code, code)
    }

    test("a segment that starts with a letter is generated as it always was") {
        val result = result()
        val code = result.code("Plain")
        assertContains(code, "public class Plain internal constructor(")
        assertContains(code, "invoke(method: Body.Method? = null)")
        assertContains(result.code("Api"), "public val plain: Plain = Plain(__client)")
        assertEquals(emptyList(), result.diagnostics)
    }
}

internal val digitLeadingPathSegmentDocument = $$"""
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/2010-04-01/Apps": { "post": {
          "requestBody": { "content": { "application/x-www-form-urlencoded": { "schema": {
            "type": "object", "properties": { "Method": { "type": "string", "enum": ["GET", "POST"] } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/2010-04-01/Accounts": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "name": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "name": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/2010-04-01/Accounts/{sid}/Calls": { "post": {
          "parameters": [ { "name": "sid", "in": "path", "required": true, "schema": { "type": "string" } } ],
          "requestBody": { "content": { "application/x-www-form-urlencoded": { "schema": {
            "type": "object", "properties": { "Status": { "type": "string", "enum": ["queued", "done"] } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/plain/2/Items": { "post": {
          "requestBody": { "content": { "application/x-www-form-urlencoded": { "schema": {
            "type": "object", "properties": { "Kind": { "type": "string", "enum": ["a", "b"] } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/plain/Accounts": { "post": {
          "requestBody": { "content": { "application/x-www-form-urlencoded": { "schema": {
            "type": "object", "properties": { "Method": { "type": "string", "enum": ["GET", "POST"] } } } } } },
          "responses": { "204": { "description": "ok" } }
        } }
      }
    }
    """.trimIndent()
