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
 * A case of an overloaded body (a `oneOf` body, one `invoke` per case) that is itself a union is declared in the
 * operation, next to the cases that are objects, and its overload names it there: `invoke(body: MMS)` for `Post.MMS`.
 * The overload named it `Post.Body.MMS`, which is declared nowhere, so the client did not compile.
 * `OverloadedUnionBodyRuntimeTest` sends each overload.
 *
 * - `SMS`: a `oneOf` of one object, which is an object.
 * - `MMS`: a `oneOf` of two objects, a union with the cases `B` and `C`.
 */
val overloadedUnionBodySpec by testSuite {
    renderSpec(overloadedUnionBodyDocument, "client/overloaded-union-body") { apiTree, config ->
        apiTree.render(config)
    }

    test("the overload of a case that is a union names the type the operation declares") {
        val result = OpenAPI.fromJson(overloadedUnionBodyDocument).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
        )
        val code = result.files.joinToString("\n") { it.toString() }
        assertContains(code, "invoke(body: SMS)")
        assertContains(code, "invoke(body: MMS)")
        assertContains(code, "public sealed interface MMS")
        assertFalse("Post.Body" in code, "No type is declared under Post.Body:\n$code")
    }
}

private val overloadedUnionBodyDocument = """
    {
      "openapi": "3.0.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/query": { "post": {
          "responses": { "200": { "description": "ok" } },
          "requestBody": { "required": true, "content": { "application/json": { "schema": { "oneOf": [
            { "title": "SMS", "oneOf": [
              { "type": "object", "required": ["a"], "properties": { "a": { "type": "string" } } } ] },
            { "title": "MMS", "oneOf": [
              { "type": "object", "required": ["b"], "properties": { "b": { "type": "string" } } },
              { "type": "object", "required": ["c"], "properties": { "c": { "type": "string" } } } ] } ] } } } }
        } }
      }
    }
    """.trimIndent()
