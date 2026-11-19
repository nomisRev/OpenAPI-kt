package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * A JSON `null` member of an `enum` means the value may be `null`: the enum is generated as the enum of its other
 * members (an integer or boolean enum keeps its typed serializer, a string enum has no `Null("null")` entry), and every
 * use of it is nullable, as if the schema were declared nullable. `EnumNullMemberRuntimeTest` decodes and encodes it.
 *
 * - `MaybeCode`, `MaybeName`, `MaybeFlag`: integer, string and boolean component enums with a `null` member.
 * - `Holder`: the components through a `$ref` (required and optional), inline enums with a `null` member (required,
 *   optional, optional with `type: [integer, "null"]`, with `default: null`), and an array of `$ref` items.
 * - `MaybeCodeOrCount`: a union of the integer enum with a `null` member and an integer.
 * - `OpenStatus`: an open enum (`anyOf` of a string enum with a `null` member and a string), on `Holder.status`.
 * - `Holder.onlyNull`: an enum whose only member is `null`, the nullable `String` (with a warning).
 * - `/code` and `/codes` respond with the component and an array of it, `/codes` takes a required `$ref` and an
 *   optional inline query parameter with a `null` member (the latter with `default: null`); `/holders` takes and returns a `Holder`.
 */
val enumNullMemberSpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/code": { "get": { "responses": { "200": { "description": "ok", "content": {
              "application/json": { "schema": { "$ref": "#/components/schemas/MaybeCode" } } } } } } },
            "/codes": { "get": {
              "parameters": [
                { "name": "code", "in": "query", "required": true, "schema": { "$ref": "#/components/schemas/MaybeCode" } },
                { "name": "level", "in": "query", "schema": { "type": "integer", "enum": [1, 2, null], "default": null } }
              ],
              "responses": { "200": { "description": "ok", "content": {
              "application/json": { "schema": { "type": "array", "items": { "$ref": "#/components/schemas/MaybeCode" } } } } } } } },
            "/codeOrCount": { "get": { "responses": { "200": { "description": "ok", "content": {
              "application/json": { "schema": { "$ref": "#/components/schemas/MaybeCodeOrCount" } } } } } } },
            "/holders": { "post": {
              "requestBody": { "required": true, "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Holder" } } } },
              "responses": { "200": { "description": "ok", "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Holder" } } } } } } }
          },
          "components": {
            "schemas": {
              "MaybeCode": { "type": "integer", "enum": [300, 600, null] },
              "MaybeName": { "type": "string", "enum": ["alpha", "beta", null] },
              "MaybeFlag": { "type": "boolean", "enum": [true, null] },
              "MaybeCodeOrCount": { "oneOf": [{ "$ref": "#/components/schemas/MaybeCode" }, { "type": "integer" }] },
              "OpenStatus": { "anyOf": [{ "type": "string", "enum": ["open", "closed", null] }, { "type": "string" }] },
              "Holder": {
                "type": "object",
                "properties": {
                  "code": { "$ref": "#/components/schemas/MaybeCode" },
                  "optionalCode": { "$ref": "#/components/schemas/MaybeCode" },
                  "name": { "$ref": "#/components/schemas/MaybeName" },
                  "flag": { "$ref": "#/components/schemas/MaybeFlag" },
                  "level": { "type": "integer", "enum": [1, 2, null] },
                  "optionalLevel": { "type": "integer", "enum": [1, 2, null] },
                  "nullableLevel": { "type": ["integer", "null"], "enum": [1, 2, null] },
                  "defaultLevel": { "type": "integer", "enum": [1, 2, null], "default": null },
                  "codes": { "type": "array", "items": { "$ref": "#/components/schemas/MaybeCode" } },
                  "status": { "$ref": "#/components/schemas/OpenStatus" },
                  "onlyNull": { "type": "string", "enum": [null] }
                },
                "required": ["code", "name", "flag", "level", "codes"]
              }
            }
          }
        }
        """.trimIndent(),
        "client/nullable-enum-member",
    )
}
