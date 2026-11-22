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
 * An inline object with `properties` and a typed `additionalProperties` declares the class `AdditionalProperties` for
 * the inline type of the additional properties. When the object is rendered under another name than the one of its
 * context, the `additional` property and the serializer name that class where it is declared, in the rendered owner.
 * They named it under the context name (`Post.Response.AdditionalProperties`), which is declared nowhere, so the
 * client did not compile. `AdditionalPropertiesRenamedOwnerRuntimeTest` decodes and encodes each.
 *
 * - `/items`: the owner is the item of a response array, named after its property (`X`).
 * - `/cases`: the owner is a response case (`Response.Ok`), next to a `default`.
 * - `/bodies`: the owner is a case of an overloaded body (`Post.Open`).
 */
val additionalPropertiesRenamedOwnerSpec by testSuite {
    renderSpec(additionalPropertiesRenamedOwnerDocument, "client/additional-properties-renamed-owner") { apiTree, config ->
        apiTree.render(config)
    }

    test("the additional properties name their type in the rendered owner") {
        val result = OpenAPI.fromJson(additionalPropertiesRenamedOwnerDocument).toApiTree()
            .generateClientWithDiagnostics(
                RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
            )
        val code = result.files.joinToString("\n") { it.toString() }
        assertContains(code, "public data class X(")
        assertContains(code, "public data class Ok(")
        assertContains(code, "public data class Open(")
        assertFalse(
            "Response.AdditionalProperties" in code,
            "No type is declared as Response.AdditionalProperties:\n$code",
        )
        assertFalse("Post.Body" in code, "No type is declared under Post.Body:\n$code")
        assertFalse("Post_Body" in code, "No check is declared for a type under Post.Body:\n$code")
    }
}

private val additionalPropertiesRenamedOwnerDocument = """
    {
      "openapi": "3.0.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/items": { "post": {
          "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": {
            "type": "array", "items": {
              "type": "object",
              "properties": { "x": { "type": "string" } },
              "additionalProperties": { "type": "object", "properties": { "a": { "type": "string" } } } } } } } } }
        } },
        "/cases": { "post": {
          "responses": {
            "200": { "description": "ok", "content": { "application/json": { "schema": {
              "type": "object",
              "properties": { "x": { "type": "string" } },
              "additionalProperties": { "type": "object", "properties": { "a": { "type": "string" } } } } } } },
            "default": { "description": "e", "content": { "application/json": { "schema": {
              "type": "object", "properties": { "m": { "type": "string" } } } } } } }
        } },
        "/bodies": { "post": {
          "responses": { "200": { "description": "ok" } },
          "requestBody": { "required": true, "content": { "application/json": { "schema": { "oneOf": [
            { "title": "Open", "type": "object", "required": ["y"],
              "properties": { "y": { "type": "string" } },
              "additionalProperties": { "type": "object", "properties": { "a": { "type": "string" } } } },
            { "title": "Closed", "type": "object", "required": ["z"],
              "properties": { "z": { "type": "string" } } } ] } } } }
        } }
      }
    }
    """.trimIndent()
