package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.GenerationDiagnosticSeverity
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals

/**
 * An OpenAPI 3.0 document with enums that have a `null` member, each next to the same enum declared `nullable: true`
 * without the member (`Declared*`), which it must generate and behave like. `EnumNullMemberOas30RuntimeTest` decodes
 * and encodes it under several `Json` configurations, and checks every kind of parameter on the wire.
 *
 * - `Code` / `Name`: integer and string enums with a `null` member and no `nullable`.
 * - `NullableCode` / `NullableName`: the same, also `nullable: true`.
 * - `DeclaredCode` / `DeclaredName`: `nullable: true`, no `null` member.
 * - `Holder`: each of them as a required and an optional `$ref`, `allOf: [{$ref}], nullable: true` of `Code` and of a
 *   non-null `PlainCode`, and inline enums with `default: null` (null member, and declared nullable).
 * - `/items/{code}`: a path parameter of `Code`; `/labels/{label}/codes/{code}`: an inline one after a string.
 * - `/search`: query (`$ref` and inline), header and cookie parameters, and query arrays of `Code` and of an inline
 *   enum with a `null` member, whose items are nullable: `List<Code?>`, a `null` item left out of the request, with
 *   a warning (`issues/query-array-nullable-items-refused.md`). `/codeForms`: form-urlencoded array fields of the same.
 * - `/forms` and `/uploads`: a form-urlencoded and a multipart body of the enums.
 */
val enumNullMemberOas30Spec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.0.3",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/holders": { "post": {
              "requestBody": { "required": true, "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Holder" } } } },
              "responses": { "200": { "description": "ok", "content": {
                "application/json": { "schema": { "$ref": "#/components/schemas/Holder" } } } } } } },
            "/items/{code}": { "get": {
              "parameters": [{ "name": "code", "in": "path", "required": true, "schema": { "$ref": "#/components/schemas/Code" } }],
              "responses": { "204": { "description": "ok" } } } },
            "/labels/{label}/codes/{code}": { "get": {
              "parameters": [
                { "name": "label", "in": "path", "required": true, "schema": { "type": "string" } },
                { "name": "code", "in": "path", "required": true, "schema": { "type": "integer", "enum": [1, 2, null] } }
              ],
              "responses": { "204": { "description": "ok" } } } },
            "/search": { "get": {
              "parameters": [
                { "name": "code", "in": "query", "required": true, "schema": { "$ref": "#/components/schemas/Code" } },
                { "name": "name", "in": "query", "schema": { "$ref": "#/components/schemas/Name" } },
                { "name": "declared", "in": "query", "schema": { "$ref": "#/components/schemas/DeclaredCode" } },
                { "name": "level", "in": "query", "schema": { "type": "integer", "enum": [1, 2, null] } },
                { "name": "kind", "in": "query", "schema": { "type": "string", "enum": ["a", "b", null] } },
                { "name": "codes", "in": "query", "schema": { "type": "array", "items": { "$ref": "#/components/schemas/Code" } } },
                { "name": "levels", "in": "query", "schema": { "type": "array", "items": { "type": "integer", "enum": [1, 2, null] } } },
                { "name": "X-Code", "in": "header", "schema": { "$ref": "#/components/schemas/Code" } },
                { "name": "X-Kind", "in": "header", "schema": { "type": "string", "enum": ["a", "b", null] } },
                { "name": "X-Declared", "in": "header", "schema": { "$ref": "#/components/schemas/DeclaredCode" } },
                { "name": "session", "in": "cookie", "schema": { "$ref": "#/components/schemas/Code" } }
              ],
              "responses": { "204": { "description": "ok" } } } },
            "/codeForms": { "post": {
              "requestBody": { "required": true, "content": {
                "application/x-www-form-urlencoded": { "schema": { "type": "object", "properties": {
                  "codes": { "type": "array", "items": { "$ref": "#/components/schemas/Code" } },
                  "levels": { "type": "array", "items": { "type": "integer", "enum": [1, 2, null] } }
                } } } } },
              "responses": { "204": { "description": "ok" } } } },
            "/forms": { "post": {
              "requestBody": { "required": true, "content": {
                "application/x-www-form-urlencoded": { "schema": { "$ref": "#/components/schemas/Fields" } } } },
              "responses": { "204": { "description": "ok" } } } },
            "/uploads": { "post": {
              "requestBody": { "required": true, "content": {
                "multipart/form-data": { "schema": { "$ref": "#/components/schemas/Fields" } } } },
              "responses": { "204": { "description": "ok" } } } }
          },
          "components": {
            "schemas": {
              "Code": { "type": "integer", "enum": [300, 600, null] },
              "NullableCode": { "type": "integer", "nullable": true, "enum": [300, 600, null] },
              "DeclaredCode": { "type": "integer", "nullable": true, "enum": [300, 600] },
              "PlainCode": { "type": "integer", "enum": [300, 600] },
              "Name": { "type": "string", "enum": ["alpha", "beta", null] },
              "NullableName": { "type": "string", "nullable": true, "enum": ["alpha", "beta", null] },
              "DeclaredName": { "type": "string", "nullable": true, "enum": ["alpha", "beta"] },
              "PlainName": { "type": "string", "enum": ["alpha", "beta"] },
              "Holder": {
                "type": "object",
                "properties": {
                  "code": { "$ref": "#/components/schemas/Code" },
                  "nullableCode": { "$ref": "#/components/schemas/NullableCode" },
                  "declaredCode": { "$ref": "#/components/schemas/DeclaredCode" },
                  "name": { "$ref": "#/components/schemas/Name" },
                  "nullableName": { "$ref": "#/components/schemas/NullableName" },
                  "declaredName": { "$ref": "#/components/schemas/DeclaredName" },
                  "optionalCode": { "$ref": "#/components/schemas/Code" },
                  "optionalDeclaredCode": { "$ref": "#/components/schemas/DeclaredCode" },
                  "optionalName": { "$ref": "#/components/schemas/Name" },
                  "optionalDeclaredName": { "$ref": "#/components/schemas/DeclaredName" },
                  "wrappedCode": { "allOf": [{ "$ref": "#/components/schemas/Code" }], "nullable": true },
                  "wrappedPlainCode": { "allOf": [{ "$ref": "#/components/schemas/PlainCode" }], "nullable": true },
                  "defaultLevel": { "type": "integer", "enum": [1, 2, null], "default": null },
                  "defaultDeclaredLevel": { "type": "integer", "nullable": true, "enum": [1, 2], "default": null }
                },
                "required": ["code", "nullableCode", "declaredCode", "name", "nullableName", "declaredName", "wrappedCode", "wrappedPlainCode"]
              },
              "Fields": {
                "type": "object",
                "properties": {
                  "code": { "$ref": "#/components/schemas/Code" },
                  "requiredDeclared": { "$ref": "#/components/schemas/DeclaredCode" },
                  "declared": { "$ref": "#/components/schemas/DeclaredCode" },
                  "name": { "$ref": "#/components/schemas/Name" },
                  "declaredName": { "$ref": "#/components/schemas/DeclaredName" },
                  "plainName": { "$ref": "#/components/schemas/PlainName" },
                  "level": { "type": "integer", "enum": [1, 2, null] },
                  "kind": { "type": "string", "enum": ["a", "b", null] }
                },
                "required": ["code", "requiredDeclared"]
              }
            }
          }
        }
        """.trimIndent(),
        "client/nullable-enum-member-oas30",
    )

    // An enum with a `null` member is nullable, so an array of it has nullable items: the parameter or form field keeps
    // them (`List<Code?>`), leaves a `null` item out of the request and is reported with a warning, exactly as an array
    // of the enum declared `nullable: true` (`issues/query-array-nullable-items-refused.md`);
    // `EnumNullMemberOas30RuntimeTest` sends `[300, null, 600]` as `codes=300&codes=600`.
    fun arrayApi(items: String) = $$"""
        {
          "openapi": "3.0.3",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/items": { "get": {
              "parameters": [{ "name": "codes", "in": "query", "schema": { "type": "array", "items": $$items } }],
              "responses": { "204": { "description": "ok" } } } },
            "/forms": { "post": {
              "requestBody": { "required": true, "content": { "application/x-www-form-urlencoded": { "schema": {
                "type": "object", "properties": { "codes": { "type": "array", "items": $$items } } } } } },
              "responses": { "204": { "description": "ok" } } } }
          }
        }
        """.trimIndent()

    suspend fun arrayDiagnostics(items: String): List<Pair<GenerationDiagnosticSeverity, String>> =
        OpenAPI.fromJson(arrayApi(items)).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))
        ).diagnostics.map { it.severity to it.message }

    test("a query array and a form array field of an enum with a null member leave out null items, with a warning") {
        val withMember = arrayDiagnostics("""{ "type": "integer", "enum": [300, 600, null] }""")
        val declared = arrayDiagnostics("""{ "type": "integer", "nullable": true, "enum": [300, 600] }""")
        val plain = arrayDiagnostics("""{ "type": "integer", "enum": [300, 600] }""")
        assertEquals(
            listOf(
                GenerationDiagnosticSeverity.Warning to "GET /items parameter codes: items are nullable, but a null " +
                    "item has no defined serialization in a query; null items are left out of the request.",
                GenerationDiagnosticSeverity.Warning to "POST /forms form field codes: items are nullable, but a null " +
                    "item has no defined serialization in a form; null items are left out of the request.",
            ),
            withMember,
        )
        assertEquals(declared, withMember)
        assertEquals(emptyList(), plain)
    }
}
