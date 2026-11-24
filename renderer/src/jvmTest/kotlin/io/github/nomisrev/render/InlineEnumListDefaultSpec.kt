package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * The default of an array parameter whose items are an inline enum (`issues/inline-enum-list-default-qualifier.md`)
 * names the enum where its class is declared: the class of the operation, or the class of the path when the
 * operations of the path share the parameter. It named the enum under the class of the path alone
 * (`listOf(Inclusions.Sort.CreatedAt)` for `Inclusions.Get.Sort`), which did not compile.
 * `InlineEnumListDefaultRuntimeTest` sends the requests.
 *
 * - `/inclusions`: one operation, the enum is `Inclusions.Get.Sort`.
 * - `/summaries/imagetags`: a path of two segments (anchore.io).
 * - `/shared`: two operations with one parameter, the enum is `Shared.Sort`.
 * - `/2/events`: a path whose first segment is a digit (twitter.com), with a default of two entries.
 * - `/required`: a required parameter keeps its default too.
 */
val inlineEnumListDefaultSpec by testSuite {
    renderSpec(
        inlineEnumListDefaultDocument,
        "client/inline-enum-list-default",
    ) { apiTree, config -> apiTree.render(config) }
}

private const val SORT =
    """{ "in": "query", "name": "sort", "schema": { "type": "array", "default": ["created_at"],
                "items": { "type": "string", "enum": ["created_at", "id"] } } }"""

private val inlineEnumListDefaultDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/inclusions": {
          "get": {
            "parameters": [$SORT],
            "responses": { "204": { "description": "ok" } }
          }
        },
        "/summaries/imagetags": {
          "get": {
            "parameters": [
              { "in": "query", "name": "image_status", "schema": { "type": "array", "default": ["active"],
                "items": { "type": "string", "enum": ["all", "active", "deleting"] } } }
            ],
            "responses": { "204": { "description": "ok" } }
          }
        },
        "/shared": {
          "get": {
            "parameters": [$SORT],
            "responses": { "204": { "description": "ok" } }
          },
          "delete": {
            "parameters": [$SORT],
            "responses": { "204": { "description": "ok" } }
          }
        },
        "/2/events": {
          "get": {
            "parameters": [
              { "in": "query", "name": "event_types", "schema": { "type": "array",
                "default": ["MessageCreate", "ParticipantsLeave"],
                "items": { "type": "string", "enum": ["MessageCreate", "ParticipantsJoin", "ParticipantsLeave"] } } }
            ],
            "responses": { "204": { "description": "ok" } }
          }
        },
        "/required": {
          "get": {
            "parameters": [
              { "in": "query", "name": "license", "required": true, "schema": { "type": "array",
                "default": ["commercial"],
                "items": { "type": "string", "enum": ["commercial", "editorial"] } } }
            ],
            "responses": { "204": { "description": "ok" } }
          }
        }
      }
    }
    """.trimIndent()
