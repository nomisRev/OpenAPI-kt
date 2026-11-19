package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * Unions that reach themselves without an object in between: the element descriptor of such a case is deferred
 * (`deferredDescriptor`), so the serializer can be initialized (`issues/recursive-union-descriptor-crash.md`).
 * `UnionRecursiveRuntimeTest` decodes and encodes them.
 *
 * - `Tree`: an array of itself. `MaybeTree`: an array of itself or `null`. `AnyTree`: an `anyOf` of an array of itself.
 * - `Dict`: a map of itself.
 * - `Ping` and `Pong`: each an array of the other.
 * - `Outer` and `Inner`: `Outer` has `Inner` as a case, which is an array of `Outer`.
 * - `Nested`: an inline union case that is an array of `Nested`.
 * - `Expr`: a union with a discriminator (`TaggedCustom`) whose untagged case is an array of itself.
 * - `Holder`: an array of `Tree`, which does not reach `Holder`: not deferred.
 * - `Node` and `NodeOrText`: the cycle goes through an object property, which the object's own serializer does not
 *   read eagerly: not deferred.
 */
val unionRecursiveSpec by testSuite {
    renderSpec(
        unionRecursiveDocument,
        "client/union-recursive",
    ) { apiTree, config -> apiTree.render(config) }
}

private val unionNames = listOf(
    "Tree", "MaybeTree", "AnyTree", "Dict", "Ping", "Pong", "Outer", "Inner", "Nested", "Holder", "NodeOrText", "Expr",
)

private val unionRecursivePaths = unionNames.joinToString(",\n") { name ->
    $$"""
    "/$${name.replaceFirstChar(Char::lowercase)}s": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "$ref": "#/components/schemas/$$name" } } } } } } }
    """.trimIndent()
}

private val unionRecursiveDocument = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            $$unionRecursivePaths
          },
          "components": {
            "schemas": {
              "Tree": { "oneOf": [
                { "type": "string" },
                { "type": "array", "items": { "$ref": "#/components/schemas/Tree" } }
              ] },
              "MaybeTree": { "oneOf": [
                { "type": "string" },
                { "type": "array", "items": { "oneOf": [{ "$ref": "#/components/schemas/MaybeTree" }, { "type": "null" }] } }
              ] },
              "AnyTree": { "anyOf": [
                { "type": "string" },
                { "type": "array", "items": { "$ref": "#/components/schemas/AnyTree" } }
              ] },
              "Dict": { "oneOf": [
                { "type": "string" },
                { "type": "object", "additionalProperties": { "$ref": "#/components/schemas/Dict" } }
              ] },
              "Ping": { "oneOf": [
                { "type": "string" },
                { "type": "array", "items": { "$ref": "#/components/schemas/Pong" } }
              ] },
              "Pong": { "oneOf": [
                { "type": "integer" },
                { "type": "array", "items": { "$ref": "#/components/schemas/Ping" } }
              ] },
              "Outer": { "oneOf": [
                { "type": "boolean" },
                { "$ref": "#/components/schemas/Inner" }
              ] },
              "Inner": { "oneOf": [
                { "type": "string" },
                { "type": "array", "items": { "$ref": "#/components/schemas/Outer" } }
              ] },
              "Nested": { "oneOf": [
                { "type": "boolean" },
                { "oneOf": [
                  { "type": "string" },
                  { "type": "array", "items": { "$ref": "#/components/schemas/Nested" } }
                ] }
              ] },
              "Holder": { "oneOf": [
                { "type": "integer" },
                { "type": "array", "items": { "$ref": "#/components/schemas/Tree" } }
              ] },
              "Lit": { "type": "object", "required": ["kind", "value"], "properties": {
                "kind": { "type": "string" }, "value": { "type": "string" }
              } },
              "Expr": {
                "oneOf": [
                  { "$ref": "#/components/schemas/Lit" },
                  { "type": "array", "items": { "$ref": "#/components/schemas/Expr" } }
                ],
                "discriminator": { "propertyName": "kind", "mapping": { "lit": "#/components/schemas/Lit" } }
              },
              "Node": { "type": "object", "required": ["children"], "properties": {
                "children": { "type": "array", "items": { "$ref": "#/components/schemas/NodeOrText" } }
              } },
              "NodeOrText": { "oneOf": [
                { "type": "string" },
                { "$ref": "#/components/schemas/Node" }
              ] }
            }
          }
        }
        """.trimIndent()
