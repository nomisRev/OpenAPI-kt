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
 * Ktor has a request function for `get`, `post`, `put`, `delete`, `patch`, `head` and `options`, and none for
 * `trace`: `client.trace(...)` and `import io.ktor.client.request.trace` did not compile. A `trace` operation is
 * still `api.anything.trace()`, and is sent through the generic `client.request(path) { method = HttpMethod.Trace }`.
 * `TraceOperationRuntimeTest` sends each operation.
 *
 * - `/anything`: no parameters and a response without content, so the method is the whole request configuration.
 * - `/echoes/{id}`: a path, two query and a header parameter, no request body and a response with content. The query
 *   parameter named `method` is a closer name than the request builder's `method`, which is set through `this`.
 * - `/anything` also has a `get`, which keeps `client.get`.
 */
val traceOperationSpec by testSuite {
    renderSpec(traceOperationDocument, "client/trace-operation") { apiTree, config ->
        apiTree.render(config)
    }

    test("a trace operation is sent through the generic request function with the method TRACE") {
        val result = OpenAPI.fromJson(traceOperationDocument).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
        )
        val code = result.files.joinToString("\n") { it.toString() }
        assertContains(code, "public val trace: Trace")
        assertContains(code, "__client.request(\"anything\")")
        assertContains(code, "this.method = HttpMethod.Trace")
        assertContains(code, "import io.ktor.client.request.request")
        assertContains(code, "import io.ktor.http.HttpMethod")
        assertContains(code, "__client.get(\"anything\")")
        assertFalse("import io.ktor.client.request.trace" in code, "Ktor has no request function trace:\n$code")
        assertFalse("__client.trace(" in code, "Ktor has no request function trace:\n$code")
    }
}

private val traceOperationDocument = $$"""
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/anything": {
          "get": { "responses": { "200": { "description": "ok" } } },
          "trace": { "responses": { "200": { "description": "ok" } } }
        },
        "/echoes/{id}": { "trace": {
          "parameters": [
            { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } },
            { "name": "limit", "in": "query", "schema": { "type": "integer" } },
            { "name": "method", "in": "query", "schema": { "type": "string" } },
            { "name": "X-Trace-Id", "in": "header", "required": true, "schema": { "type": "string" } }
          ],
          "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": {
            "$ref": "#/components/schemas/Echo" } } } } }
        } }
      },
      "components": { "schemas": {
        "Echo": { "type": "object", "required": ["message"], "properties": { "message": { "type": "string" } } }
      } }
    }
    """.trimIndent()
