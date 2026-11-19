package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * An enum without a `type` whose members are of different JSON types (`[true, false, 0, 1]`) is an enum of its JSON
 * values. As a query, header, cookie or path parameter, or a form field, it is sent as the content of its value
 * (`true`, `0`, `a`), which `MixedEnumParameterRuntimeTest` asserts on the wire. The path parameter is one class per
 * member, as for any enum. The form fields are on a path of their own: an inline enum form field below a path that is
 * one class per member refers to a class that is not generated (reported, not fixed here).
 */
val mixedEnumParameterSpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.0.3",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/sms/{mode}": {
              "post": {
                "operationId": "postSms",
                "parameters": [
                  { "$ref": "#/components/parameters/delivered" },
                  { "name": "mode", "in": "path", "required": true, "schema": { "enum": ["fast", 1] } },
                  { "name": "X-Delivered", "in": "header", "schema": { "enum": [true, 0] } },
                  { "name": "delivered-cookie", "in": "cookie", "schema": { "enum": [true, 0] } }
                ],
                "responses": { "204": { "description": "No Content" } }
              }
            },
            "/forms": {
              "post": {
                "operationId": "postForm",
                "requestBody": {
                  "content": {
                    "application/x-www-form-urlencoded": {
                      "schema": {
                        "type": "object",
                        "required": ["flag"],
                        "properties": {
                          "flag": { "enum": [true, false, 0, 1] },
                          "label": { "enum": ["a", 1] }
                        }
                      }
                    }
                  }
                },
                "responses": { "204": { "description": "No Content" } }
              }
            }
          },
          "components": {
            "parameters": {
              "delivered": {
                "name": "delivered",
                "in": "query",
                "required": true,
                "schema": { "enum": [true, false, 0, 1] }
              }
            }
          }
        }
        """.trimIndent(),
        "client/mixed-enum-parameter"
    )
}
