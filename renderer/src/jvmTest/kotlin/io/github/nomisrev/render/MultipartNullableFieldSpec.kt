package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * A multipart field that is required and nullable (`issues/multipart-field-required-nullable.md`). Multipart has no
 * `null`, so a `null` field is left out, the same as the writer of a form-urlencoded body does. The field was appended
 * without a check, and `append("redirect", redirect)` of a `String?` did not compile.
 * `MultipartNullableFieldRuntimeTest` sends the requests.
 *
 * - `account`: required, not nullable: appended without a check.
 * - `redirect`, `amount`, `meta`: required and nullable (a string, an integer, an object sent as JSON): no default,
 *   left out when `null`.
 * - `note`: optional: left out when `null`, as before.
 * - `/form-payments`: the same fields as a form-urlencoded body.
 */
val multipartNullableFieldSpec by testSuite {
    renderSpec(
        multipartNullableFieldDocument,
        "client/multipart-nullable-field",
    ) { apiTree, config -> apiTree.render(config) }
}

private val multipartNullableFieldDocument = $$"""
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/payments": {
          "post": {
            "requestBody": { "required": true, "content": { "multipart/form-data": {
              "schema": { "$ref": "#/components/schemas/Payment" } } } },
            "responses": { "204": { "description": "ok" } }
          }
        },
        "/form-payments": {
          "post": {
            "requestBody": { "required": true, "content": { "application/x-www-form-urlencoded": {
              "schema": {
                "type": "object",
                "required": ["account", "redirect", "amount"],
                "properties": {
                  "account": { "type": "string" },
                  "redirect": { "type": "string", "nullable": true },
                  "amount": { "type": "integer", "nullable": true },
                  "note": { "type": "string" }
                }
              } } } },
            "responses": { "204": { "description": "ok" } }
          }
        }
      },
      "components": {
        "schemas": {
          "Payment": {
            "type": "object",
            "required": ["account", "redirect", "amount", "meta"],
            "properties": {
              "account": { "type": "string" },
              "redirect": { "type": "string", "format": "uri", "nullable": true },
              "amount": { "type": "integer", "nullable": true },
              "meta": { "type": "object", "nullable": true, "required": ["tag"],
                "properties": { "tag": { "type": "string" } } },
              "note": { "type": "string" }
            }
          }
        }
      }
    }
    """.trimIndent()
