package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * A discriminator without a mapping on a base that subtypes extend through `allOf`, the implicit mapping: each
 * subtype is a case under its schema name, and `Default`, the base itself, is the case of every other tag.
 *
 * `DirectoryObject` is windows.net:graphrbac's: `objectType` required, a readOnly `objectId`, `additionalProperties:
 * {type: object}`, subtypes that declare `type: object` and their properties next to `allOf`. `User` does not confirm
 * its tag, so it keeps `objectType` and checks nothing; `ADGroup` confirms the tag `Group` by AutoRest's
 * `x-ms-discriminator-value`, as graphrbac's does, and `Application` the tag `App` by a single-value enum. `Report` is nexmo.com:reports': its enum of `product`
 * lists every subtype, so each is confirmed, and `SmsReport` has two `allOf` `$ref`s and redeclares the enum.
 * `object` is bitbucket.org's: a base named `object` with `additionalProperties: true`, an intermediate `account`
 * whose subtype `team` is a case of the top, and `pipeline_selector`, which redeclares `type` as a multi-value enum.
 * `DiscriminatorWithoutMappingRuntimeTest` decodes and encodes them.
 */
val discriminatorWithoutMappingSpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.0.3",
          "info": { "title": "Directory", "version": "1" },
          "paths": {
            "/directoryObjects": {
              "get": {
                "responses": { "200": { "description": "ok", "content": { "application/json": {
                  "schema": { "type": "array", "items": { "$ref": "#/components/schemas/DirectoryObject" } } } } } }
              }
            },
            "/users": {
              "post": {
                "requestBody": { "required": true, "content": { "application/json": {
                  "schema": { "$ref": "#/components/schemas/User" } } } },
                "responses": { "201": { "description": "created", "content": { "application/json": {
                  "schema": { "$ref": "#/components/schemas/User" } } } } }
              }
            },
            "/groups/{id}": {
              "get": {
                "parameters": [ { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } } ],
                "responses": { "200": { "description": "ok", "content": { "application/json": {
                  "schema": { "$ref": "#/components/schemas/ADGroup" } } } } }
              }
            },
            "/applications/{id}": {
              "get": {
                "parameters": [ { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } } ],
                "responses": { "200": { "description": "ok", "content": { "application/json": {
                  "schema": { "$ref": "#/components/schemas/Application" } } } } }
              }
            },
            "/reports": {
              "get": {
                "responses": { "200": { "description": "ok", "content": { "application/json": {
                  "schema": { "type": "array", "items": { "$ref": "#/components/schemas/Report" } } } } } }
              }
            },
            "/objects": {
              "get": {
                "responses": { "200": { "description": "ok", "content": { "application/json": {
                  "schema": { "type": "array", "items": { "$ref": "#/components/schemas/object" } } } } } }
              }
            },
            "/selectors/{id}": {
              "get": {
                "parameters": [ { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } } ],
                "responses": { "200": { "description": "ok", "content": { "application/json": {
                  "schema": { "$ref": "#/components/schemas/pipeline_selector" } } } } }
              }
            },
            "/holders/{id}": {
              "get": {
                "parameters": [ { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } } ],
                "responses": { "200": { "description": "ok", "content": { "application/json": {
                  "schema": { "$ref": "#/components/schemas/Holder" } } } } }
              }
            }
          },
          "components": { "schemas": {
            "DirectoryObject": {
              "type": "object",
              "required": ["objectType"],
              "properties": {
                "objectId": { "type": "string", "readOnly": true },
                "objectType": { "type": "string" },
                "deletionTimestamp": { "type": "string", "readOnly": true }
              },
              "additionalProperties": { "type": "object" },
              "discriminator": { "propertyName": "objectType" }
            },
            "User": {
              "type": "object",
              "allOf": [ { "$ref": "#/components/schemas/DirectoryObject" } ],
              "properties": { "mail": { "type": "string" }, "displayName": { "type": "string" } }
            },
            "ADGroup": {
              "type": "object",
              "allOf": [ { "$ref": "#/components/schemas/DirectoryObject" } ],
              "properties": { "displayName": { "type": "string" }, "mailEnabled": { "type": "boolean" } },
              "x-ms-discriminator-value": "Group"
            },
            "Application": {
              "type": "object",
              "allOf": [ { "$ref": "#/components/schemas/DirectoryObject" } ],
              "properties": { "objectType": { "type": "string", "enum": ["App"] }, "appId": { "type": "string" } }
            },
            "Product": { "type": "string", "enum": ["SmsReport", "VoiceReport"] },
            "Report": {
              "type": "object",
              "required": ["product", "account_id"],
              "properties": { "product": { "$ref": "#/components/schemas/Product" }, "account_id": { "type": "string" } },
              "discriminator": { "propertyName": "product" }
            },
            "Filters": { "type": "object", "properties": { "direction": { "type": "string" } } },
            "SmsReport": {
              "allOf": [ { "$ref": "#/components/schemas/Report" }, { "$ref": "#/components/schemas/Filters" } ],
              "properties": { "product": { "$ref": "#/components/schemas/Product" } }
            },
            "VoiceReport": {
              "allOf": [ { "$ref": "#/components/schemas/Report" } ],
              "properties": { "callDuration": { "type": "integer" } }
            },
            "object": {
              "type": "object",
              "required": ["type"],
              "properties": { "type": { "type": "string" }, "links": { "type": "object" } },
              "additionalProperties": true,
              "discriminator": { "propertyName": "type" }
            },
            "account": {
              "allOf": [ { "$ref": "#/components/schemas/object" },
                { "type": "object", "properties": { "username": { "type": "string" } } } ]
            },
            "team": {
              "allOf": [ { "$ref": "#/components/schemas/account" },
                { "type": "object", "properties": { "members": { "type": "integer" } } } ]
            },
            "pipeline_selector": {
              "allOf": [ { "$ref": "#/components/schemas/object" },
                { "type": "object", "required": ["type"], "properties": {
                  "type": { "type": "string", "enum": ["branches", "tags", "default"] },
                  "pattern": { "type": "string" } } } ]
            },
            "Holder": {
              "type": "object",
              "required": ["member", "members", "either"],
              "properties": {
                "member": { "$ref": "#/components/schemas/DirectoryObject" },
                "members": { "type": "array", "items": { "$ref": "#/components/schemas/object" } },
                "either": { "oneOf": [ { "$ref": "#/components/schemas/Report" }, { "type": "string" } ] }
              }
            }
          } }
        }
        """.trimIndent(),
        "client/discriminator-without-mapping",
    ) { apiTree, config -> apiTree.render(config) }
}
