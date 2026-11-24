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
 * The inline type of a property of a flattened body is declared in the class of the operation
 * (`issues/flattened-body-hoisted-type-name-collision.md`). When that class declares its name already, the type gets
 * the prefix a colliding argument gets; it was declared a second time under the one name, which did not compile.
 * `FlattenedBodyTypeNameRuntimeTest` sends the requests.
 *
 * - `/mappings`: property `response` next to an inline response (wiremock.org:admin):
 *   `invoke(response: BodyResponse? = null): Response`. The union below the property keeps its `admits` helpers.
 * - `/bucket`: query parameter `delete` with an inline enum next to property `Delete` (amazonaws.com:s3):
 *   `invoke(delete: Delete, bodyDelete: BodyDelete)`.
 * - `/tagged`: the type of the parameter `tagging` is shared by the operations of the path and declared in its class
 *   (amazonaws.com:s3 too): the name is taken all the same, `invoke(tagging: Tagging, bodyTagging: BodyTagging)`. A
 *   `Put.Tagging` would hide `Tagged.Tagging` in the class of the operation.
 * - `/mail`: property `body`: `invoke(body: BodyBody? = null)`.
 * - `/numbered`: properties `bodyBody` and `body`: `BodyBody` is taken by the first, the second is `BodyBody2`.
 * - `/pair`: properties `foo-bar` and `foo_bar` are `fooBar: FooBar` and `foo_bar: Foo_bar`: each has its own type.
 * - `/plain`: nothing is taken, the types keep their names (`Delete`, `Response` of an operation without a response type).
 */
val flattenedBodyTypeNameSpec by testSuite {
    renderSpec(
        flattenedBodyTypeNameDocument,
        "client/flattened-body-type-name",
    ) { apiTree, config -> apiTree.render(config) }

    test("a type of a flattened body property that is renamed is reported") {
        val result = OpenAPI.fromJson(flattenedBodyTypeNameDocument).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test", apiPackage = "test", targets = setOf(KmpTarget.JVM))
        )
        val prefix = "the class of the operation declares another type of that name, so the request body's prefix is added."
        val numbered = "an earlier type of the request body has the same name, so the first free number from 2 is appended."
        assertEquals(
            listOf(
                "POST /mappings: the type of request body property 'response' is generated as 'BodyResponse': $prefix",
                "POST /bucket: the type of request body property 'Delete' is generated as 'BodyDelete': $prefix",
                "PUT /tagged: the type of request body property 'Tagging' is generated as 'BodyTagging': $prefix",
                "POST /mail: the type of request body property 'body' is generated as 'BodyBody': $prefix",
                "POST /numbered: the type of request body property 'body' is generated as 'BodyBody2': $numbered",
            ).sorted(),
            result.diagnostics.map { it.message }.filter { "the type of" in it }.sorted(),
        )
        assertTrue(result.diagnostics.all { it.severity == GenerationDiagnosticSeverity.Warning })
    }
}

private val flattenedBodyTypeNameDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/mappings": {
          "post": {
            "requestBody": { "content": { "application/json": { "schema": {
              "type": "object",
              "properties": {
                "response": { "type": "object", "properties": {
                  "delay": { "oneOf": [
                    { "type": "object", "properties": { "median": { "type": "number" }, "type": { "type": "string", "enum": ["lognormal"] } } },
                    { "type": "object", "properties": { "lower": { "type": "integer" }, "type": { "type": "string", "enum": ["uniform"] } } }
                  ] }
                } }
              }
            } } } },
            "responses": { "201": { "description": "ok", "content": { "application/json": { "schema": {
              "type": "object",
              "properties": { "id": { "type": "string" } }
            } } } } }
          }
        },
        "/bucket": {
          "post": {
            "parameters": [
              { "name": "delete", "in": "query", "required": true, "schema": { "type": "string", "enum": ["true"] } }
            ],
            "requestBody": { "required": true, "content": { "application/json": { "schema": {
              "type": "object",
              "required": ["Delete"],
              "properties": {
                "Delete": { "type": "object", "properties": { "Quiet": { "type": "boolean" } } }
              }
            } } } },
            "responses": { "204": { "description": "ok" } }
          }
        },
        "/tagged": {
          "delete": {
            "parameters": [
              { "name": "tagging", "in": "query", "required": true, "schema": { "type": "string", "enum": ["true"] } }
            ],
            "responses": { "204": { "description": "ok" } }
          },
          "put": {
            "parameters": [
              { "name": "tagging", "in": "query", "required": true, "schema": { "type": "string", "enum": ["true"] } }
            ],
            "requestBody": { "required": true, "content": { "application/json": { "schema": {
              "type": "object",
              "required": ["Tagging"],
              "properties": {
                "Tagging": { "type": "object", "properties": { "Key": { "type": "string" } } }
              }
            } } } },
            "responses": { "204": { "description": "ok" } }
          }
        },
        "/mail": {
          "post": {
            "requestBody": { "content": { "application/json": { "schema": {
              "type": "object",
              "properties": {
                "body": { "type": "object", "properties": { "text": { "type": "string" } } }
              }
            } } } },
            "responses": { "204": { "description": "ok" } }
          }
        },
        "/numbered": {
          "post": {
            "requestBody": { "content": { "application/json": { "schema": {
              "type": "object",
              "properties": {
                "bodyBody": { "type": "object", "properties": { "a": { "type": "string" } } },
                "body": { "type": "object", "properties": { "b": { "type": "integer" } } }
              }
            } } } },
            "responses": { "204": { "description": "ok" } }
          }
        },
        "/pair": {
          "post": {
            "requestBody": { "content": { "application/json": { "schema": {
              "type": "object",
              "properties": {
                "foo-bar": { "type": "object", "properties": { "a": { "type": "string" } } },
                "foo_bar": { "type": "object", "properties": { "b": { "type": "integer" } } }
              }
            } } } },
            "responses": { "204": { "description": "ok" } }
          }
        },
        "/plain": {
          "post": {
            "parameters": [
              { "name": "delete", "in": "query", "required": true, "schema": { "type": "string" } }
            ],
            "requestBody": { "required": true, "content": { "application/json": { "schema": {
              "type": "object",
              "required": ["Delete"],
              "properties": {
                "Delete": { "type": "object", "properties": { "Quiet": { "type": "boolean" } } },
                "response": { "type": "object", "properties": { "code": { "type": "integer" } } }
              }
            } } } },
            "responses": { "204": { "description": "ok" } }
          }
        }
      }
    }
    """.trimIndent()
