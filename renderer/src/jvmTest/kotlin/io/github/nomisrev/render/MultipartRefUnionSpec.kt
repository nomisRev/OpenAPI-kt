package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * A multipart body that is a `$ref` to an object with a union property
 * (`issues/review-allof-oneof-anyof-2026-11-21.md`, 4). The union is a type of the component (`Upload.Label`), in the
 * model package. It was declared a second time in the operation (`Uploads.Post.Body.Label`), in the client package,
 * which has no `UnionSerializationException`: the client did not compile. `MultipartRefUnionRuntimeTest` sends it.
 */
val multipartRefUnionSpec by testSuite {
    renderSpec(
        multipartRefUnionDocument,
        "client/multipart-ref-union",
    ) { apiTree, config -> apiTree.render(config) }
}

private val multipartRefUnionDocument = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/uploads": {
              "post": {
                "requestBody": { "required": true, "content": { "multipart/form-data": {
                  "schema": { "$ref": "#/components/schemas/Upload" } } } },
                "responses": { "204": { "description": "ok" } }
              },
              "get": { "responses": { "200": { "description": "ok", "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Upload" } } } } } }
            }
          },
          "components": {
            "schemas": {
              "Upload": { "type": "object", "required": ["label"], "properties": {
                "label": { "oneOf": [{ "type": "string" }, { "type": "integer" }] },
                "note": { "type": "string" }
              } }
            }
          }
        }
        """.trimIndent()
