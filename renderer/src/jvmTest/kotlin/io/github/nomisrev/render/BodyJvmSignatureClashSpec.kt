package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertFalse

/**
 * Request bodies of several media types are a method named after their media type each, so two of them never have
 * the same JVM signature: the JVM compares the types of the arguments by position, without their names, and without
 * nullability where the nullable type is the same JVM type. They were `invoke` overloads, a `platform declaration
 * clash` for the first three operations, so the client did not compile. `BodyJvmSignatureClashRuntimeTest` sends each
 * of them.
 *
 * - `/sharefile`: bytes, and a multipart form of one binary field: `octetStream(body: ByteArray)` and
 *   `multipart(media: ByteArray? = null)`, which were both `invoke([B)`.
 * - `/sharefile-optional`: the same, the body not required: `octetStream(body: ByteArray? = null)`.
 * - `/note`: text, and a form of one optional string field: `textPlain(body: String)` and
 *   `form(text: String? = null)`, which were both `invoke(Ljava/lang/String;)`.
 * - `/count`: a JSON integer, and a form of one optional integer field: `json(body: Int)` and
 *   `form(count: Int? = null)`. As `invoke(I)` and `invoke(Ljava/lang/Integer;)` they did not clash; they are methods
 *   all the same.
 */
val bodyJvmSignatureClashSpec by testSuite {
    renderSpec(bodyJvmSignatureClashDocument, "client/body-jvm-signature-clash") { apiTree, config ->
        apiTree.render(config)
    }

    test("bodies of several media types are a method per media type, whatever their JVM signatures") {
        val result = OpenAPI.fromJson(bodyJvmSignatureClashDocument).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
        )
        val code = result.files.joinToString("\n") { it.toString() }
        assertContains(code, "suspend fun octetStream(body: ByteArray)")
        assertContains(code, "suspend fun multipart(media: ByteArray? = null)")
        assertContains(code, "suspend fun octetStream(body: ByteArray? = null)")
        assertContains(code, "suspend fun textPlain(body: String)")
        assertContains(code, "suspend fun form(text: String? = null)")
        assertContains(code, "suspend fun json(body: Int)")
        assertContains(code, "suspend fun form(count: Int? = null)")
        // The optional body of `/sharefile-optional` keeps the `invoke()` that sends none; no body is an `invoke`.
        assertContains(code, "suspend operator fun invoke()")
        assertFalse("fun invoke(body" in code, code)
        assertFalse("fun invoke(media" in code, code)
        assertFalse("fun invoke(count" in code, code)
    }
}

private val bodyJvmSignatureClashDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/sharefile": { "post": {
          "requestBody": { "required": true, "content": {
            "application/octet-stream": { "schema": { "type": "string", "format": "binary" } },
            "multipart/form-data": { "schema": { "type": "object", "properties": {
              "media": { "type": "string", "format": "binary" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/sharefile-optional": { "post": {
          "requestBody": { "content": {
            "application/octet-stream": { "schema": { "type": "string", "format": "binary" } },
            "multipart/form-data": { "schema": { "type": "object", "properties": {
              "media": { "type": "string", "format": "binary" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/note": { "post": {
          "requestBody": { "required": true, "content": {
            "text/plain": { "schema": { "type": "string" } },
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "properties": {
              "text": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/count": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "integer", "format": "int32" } },
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "properties": {
              "count": { "type": "integer", "format": "int32" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } }
      }
    }
    """.trimIndent()
