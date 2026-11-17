package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * The keywords next to `allOf` that say what a value looks like are one more `allOf` member: AutoRest's inheritance
 * (`User: {allOf: [{$ref: DirectoryObject}], properties: {...}}`, windows.net:graphrbac) has the properties of both and
 * the component's own description, a `required` next to `allOf: [warehouse]` (shipengine.com's
 * `create_warehouse_request_body`) requires the base's properties, a component with several members has the
 * properties next to them too, and an inline `allOf: [{$ref: X}]` with properties next to it is a new inline type.
 * `AllOfSiblingsRoundTripTest` decodes and encodes these goldens.
 */
val allOfSiblingsSpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.0.3",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/users/{id}": {
              "get": {
                "operationId": "getUser",
                "parameters": [{ "name": "id", "in": "path", "required": true, "schema": { "type": "string" } }],
                "responses": {
                  "200": {
                    "description": "OK",
                    "content": { "application/json": { "schema": { "$ref": "#/components/schemas/User" } } }
                  }
                }
              }
            },
            "/profile": {
              "get": {
                "operationId": "getProfile",
                "responses": {
                  "200": {
                    "description": "OK",
                    "content": { "application/json": { "schema": { "$ref": "#/components/schemas/UserProfile" } } }
                  }
                }
              }
            },
            "/warehouses": {
              "post": {
                "operationId": "createWarehouse",
                "requestBody": {
                  "required": true,
                  "content": {
                    "application/json": { "schema": { "$ref": "#/components/schemas/create_warehouse_request_body" } }
                  }
                },
                "responses": {
                  "200": {
                    "description": "OK",
                    "content": { "application/json": { "schema": { "$ref": "#/components/schemas/warehouse" } } }
                  }
                }
              }
            }
          },
          "components": {
            "schemas": {
              "DirectoryObject": {
                "type": "object",
                "description": "Represents a directory object.",
                "properties": {
                  "objectId": { "type": "string", "description": "The object ID." },
                  "objectType": { "type": "string" }
                },
                "required": ["objectType"]
              },
              "User": {
                "allOf": [{ "$ref": "#/components/schemas/DirectoryObject" }],
                "type": "object",
                "description": "Active Directory user information.",
                "properties": {
                  "accountEnabled": { "type": "boolean" },
                  "displayName": { "type": "string" },
                  "manager": {
                    "allOf": [{ "$ref": "#/components/schemas/DirectoryObject" }],
                    "properties": { "level": { "type": "integer" } }
                  }
                },
                "required": ["displayName"]
              },
              "UserProfile": {
                "allOf": [
                  { "$ref": "#/components/schemas/DirectoryObject" },
                  { "type": "object", "properties": { "nickname": { "type": "string" } } }
                ],
                "properties": { "bio": { "type": "string" } },
                "required": ["nickname"]
              },
              "address": {
                "type": "object",
                "properties": { "city": { "type": "string" } },
                "required": ["city"]
              },
              "warehouse": {
                "type": "object",
                "properties": {
                  "warehouse_id": { "type": "string" },
                  "name": { "type": "string" },
                  "origin_address": { "$ref": "#/components/schemas/address" }
                }
              },
              "create_warehouse_request_body": {
                "allOf": [{ "$ref": "#/components/schemas/warehouse" }],
                "required": ["name", "origin_address"]
              }
            }
          }
        }
        """.trimIndent(),
        "client/allof-siblings"
    )
}
