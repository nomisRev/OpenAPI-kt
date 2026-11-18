package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * An inline body schema that admits `null` is a nullable type: an inline nullable object, an inline nullable `oneOf`,
 * and an `anyOf` with a nullable member are `Response?`, so a JSON `null` body is Kotlin `null`. `/several-statuses`
 * and `/several-media-types` are the same inline nullable object in a sealed response case and in a method per media
 * type. `/union-body` and `/object-body` take a required inline nullable request body. `InlineNullableBodyRuntimeTest`
 * calls them.
 */
val inlineNullableBodySpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.0.3",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/object": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "type": "object", "nullable": true, "properties": { "id": { "type": "string" } } } } } } } } },
            "/one-of": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "nullable": true, "oneOf": [{ "$ref": "#/components/schemas/User" }, { "type": "string" }] } } } } } } },
            "/any-of": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "anyOf": [{ "$ref": "#/components/schemas/User" }, { "type": "object", "nullable": true }] } } } } } } },
            "/several-statuses": { "get": { "responses": {
              "200": { "description": "ok", "content": { "application/json": {
                "schema": { "type": "object", "nullable": true, "properties": { "id": { "type": "string" } } } } } },
              "201": { "description": "created", "content": { "application/json": {
                "schema": { "nullable": true, "oneOf": [{ "$ref": "#/components/schemas/User" }, { "type": "string" }] } } } }
            } } },
            "/several-media-types": { "get": { "responses": { "200": { "description": "ok", "content": {
              "application/json": {
                "schema": { "type": "object", "nullable": true, "properties": { "id": { "type": "string" } } } },
              "application/vnd.api+json": {
                "schema": { "nullable": true, "oneOf": [{ "$ref": "#/components/schemas/User" }, { "type": "string" }] } }
            } } } } },
            "/union-body": { "post": {
              "requestBody": { "required": true, "content": { "application/json": {
                "schema": { "nullable": true, "oneOf": [{ "$ref": "#/components/schemas/User" }, { "type": "string" }] } } } },
              "responses": { "204": { "description": "ok" } }
            } },
            "/object-body": { "post": {
              "requestBody": { "required": true, "content": { "application/json": {
                "schema": { "type": "object", "nullable": true, "properties": { "id": { "type": "string" } } } } } },
              "responses": { "204": { "description": "ok" } }
            } }
          },
          "components": {
            "schemas": {
              "User": {
                "type": "object",
                "required": ["id"],
                "properties": { "id": { "type": "integer" } }
              }
            }
          }
        }
        """.trimIndent(),
        "client/inline-nullable-body"
    )
}
