package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Request bodies of one Kotlin signature are chosen through a `requestType` argument only when they are sent the same
 * way, with the same value: one schema as JSON and as XML is `setBody(body)` under `requestType.contentType`. Bodies
 * of one signature that are sent differently (a form as pairs, a multipart form as parts, a string as it is) are a
 * method named after their media type each, which sends its own body. They were one `invoke(…, requestType)` built
 * from the first body, which never read `requestType`. `BodyKindClashRuntimeTest` sends each of them.
 *
 * - `/form-or-multipart`, `/form-or-multipart-optional`: a form and a multipart form of the same fields:
 *   `xWwwFormUrlencoded(name, note)` and `multipartFormData(name, note)`.
 * - `/text-or-form`: a string, and a form of one required string field: `textPlain(body)` and
 *   `xWwwFormUrlencoded(text)`.
 * - `/json-or-xml`: one schema as JSON and as XML: `invoke(body, requestType)`, which reads `requestType`.
 * - `/json-or-form`: an object as JSON, and a form of other fields: two signatures, two `invoke` overloads.
 * - `/text-json-or-form`: a string as text and as JSON, and a form of one required string field: the two strings are
 *   `invoke(body, requestType)`, the form is `xWwwFormUrlencoded(text)`.
 */
val bodyKindClashSpec by testSuite {
    renderSpec(bodyKindClashDocument, "client/body-kind-clash") { apiTree, config ->
        apiTree.render(config)
    }

    suspend fun generated(): String =
        OpenAPI.fromJson(bodyKindClashDocument).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
        ).files.joinToString("\n") { it.toString() }

    test("bodies of one signature that are sent differently are a method per media type") {
        val code = generated()
        assertEquals(3, code.split("suspend fun xWwwFormUrlencoded(name: String, note: String? = null)").size, code)
        assertEquals(3, code.split("suspend fun multipartFormData(name: String, note: String? = null)").size, code)
        assertContains(code, "suspend fun textPlain(body: String)")
        assertEquals(3, code.split("suspend fun xWwwFormUrlencoded(text: String)").size, code)
        assertContains(code, "suspend operator fun invoke(body: Pet, requestType: RequestType)")
        assertContains(code, "suspend operator fun invoke(body: Pet)")
        assertContains(code, "suspend operator fun invoke(name: String)")
        assertContains(code, "suspend operator fun invoke(body: String, requestType: RequestType)")
    }

    test("every function that takes a requestType reads it") {
        val functions = generated().split("public suspend ").drop(1)
        val taking = functions.filter { "requestType: RequestType" in it }
        assertTrue(taking.isNotEmpty(), "The controls take a requestType")
        taking.forEach { function ->
            val body = function.substringAfter("requestType: RequestType")
            assertContains(body, "requestType", message = "requestType is not read:\n$function")
        }
        assertFalse(
            functions.any { "requestType: RequestType" in it && "formUrlEncode()" in it },
            "A form does not send requestType.contentType",
        )
    }
}

private val bodyKindClashDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/form-or-multipart": { "post": {
          "requestBody": { "required": true, "content": {
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" }, "note": { "type": "string" } } } },
            "multipart/form-data": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" }, "note": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/form-or-multipart-optional": { "post": {
          "requestBody": { "content": {
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" }, "note": { "type": "string" } } } },
            "multipart/form-data": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" }, "note": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/text-or-form": { "post": {
          "requestBody": { "required": true, "content": {
            "text/plain": { "schema": { "type": "string" } },
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["text"], "properties": {
              "text": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/json-or-xml": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
            "application/xml": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/json-or-form": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/text-json-or-form": { "post": {
          "requestBody": { "required": true, "content": {
            "text/plain": { "schema": { "type": "string" } },
            "application/json": { "schema": { "type": "string" } },
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["text"], "properties": {
              "text": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } }
      },
      "components": { "schemas": {
        "Pet": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } }
      } }
    }
    """.trimIndent()
