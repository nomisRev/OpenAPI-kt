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
 * A parameter or form field that is an array of nullable items, or a map of nullable values, keeps its nullable items
 * (`List<String?>`), leaves a `null` item out of the request, and is reported with a warning: a `null` item has no
 * serialization in a query, header, cookie, path or form (`issues/query-array-nullable-items-refused.md`).
 * `NullableItemParametersRuntimeTest` checks what is sent.
 *
 * The same operations twice: `client/nullable-item-parameters-oas30` spells the nullable items `nullable: true`,
 * `client/nullable-item-parameters-oas31` spells them `type: [X, "null"]`. Each has string and integer items, an
 * inline nullable enum and a `$ref` to a nullable enum (`Status`) and to a nullable integer (`Count`), in a query
 * (`form` with and without `explode`, `spaceDelimited`, `pipeDelimited`), a header, a cookie, a path (`simple` and
 * `matrix`), a query and a header map, a query parameter of a named array component (`Labels`), and form-urlencoded
 * array fields (`form` with and without `explode`).
 */
val nullableItemParametersSpec by testSuite {
    renderSpec(nullableItemDocument(Spelling.Oas30), "client/nullable-item-parameters-oas30")
    renderSpec(nullableItemDocument(Spelling.Oas31), "client/nullable-item-parameters-oas31")

    for (spelling in Spelling.entries) {
        test("${spelling.version}: every parameter and form field of nullable items is a warning, and nothing fails") {
            val diagnostics = OpenAPI.fromJson(nullableItemDocument(spelling)).toApiTree()
                .generateClientWithDiagnostics(
                    RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))
                ).diagnostics
            fun parameter(path: String, name: String, location: String) =
                "GET $path parameter $name: items are nullable, but a null item has no defined serialization in a " +
                    "$location; null items are left out of the request."
            fun field(name: String) =
                "POST /forms form field $name: items are nullable, but a null item has no defined serialization in " +
                    "a form; null items are left out of the request."
            assertEquals(
                listOf(
                    parameter("/search", "tags", "query"),
                    parameter("/search", "ids", "query"),
                    parameter("/search", "statuses", "query"),
                    parameter("/search", "levels", "query"),
                    parameter("/search", "counts", "query"),
                    parameter("/search", "X-Tags", "header"),
                    parameter("/search", "session", "cookie"),
                    parameter("/search", "labels", "query"),
                    "GET /search parameter filter: values are nullable, but a null value has no defined " +
                        "serialization in a query; null values are left out of the request.",
                    "GET /search parameter X-Filter: values are nullable, but a null value has no defined " +
                        "serialization in a header; null values are left out of the request.",
                    parameter("/items/{ids}", "ids", "path"),
                    parameter("/matrix/{ids}", "ids", "path"),
                    field("tags"),
                    field("counts"),
                    field("statuses"),
                    field("joined"),
                ).map { GenerationDiagnosticSeverity.Warning to it }.sortedBy { it.second },
                diagnostics.map { it.severity to it.message }.sortedBy { it.second },
            )
        }
    }
}

internal enum class Spelling(val version: String) {
    Oas30("3.0.3"),
    Oas31("3.1.0");

    /** A schema of [type] that also permits `null`, with the rest of its keywords in [rest]. */
    fun nullable(type: String, rest: String = ""): String = when (this) {
        Oas30 -> """{ "type": "$type", "nullable": true$rest }"""
        Oas31 -> """{ "type": ["$type", "null"]$rest }"""
    }
}

private fun nullableItemDocument(spelling: Spelling): String {
    val string = spelling.nullable("string")
    val integer = spelling.nullable("integer")
    // The `null` member of an enum is an `enum` keyword matter of its own: these enums have none.
    val level = spelling.nullable("string", """, "enum": ["low", "high"]""")
    fun array(items: String) = """{ "type": "array", "items": $items }"""
    val status = $$"""{ "$ref": "#/components/schemas/Status" }"""
    val count = $$"""{ "$ref": "#/components/schemas/Count" }"""
    fun parameter(name: String, location: String, schema: String, extra: String = "") =
        """{ "name": "$name", "in": "$location", "required": ${location == "path"}, "schema": $schema$extra }"""
    fun get(vararg parameters: String) =
        """{ "get": { "parameters": [${parameters.joinToString(",")}], "responses": { "204": { "description": "ok" } } } }"""
    return """
    {
      "openapi": "${spelling.version}",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/search": ${get(
            parameter("tags", "query", array(string)),
            parameter("ids", "query", array(integer), """, "explode": false"""),
            parameter("statuses", "query", array(status)),
            parameter("levels", "query", array(level), """, "style": "spaceDelimited""""),
            parameter("counts", "query", array(count), """, "style": "pipeDelimited""""),
            parameter("X-Tags", "header", array(string)),
            parameter("session", "cookie", array(integer)),
            parameter("filter", "query", """{ "type": "object", "additionalProperties": $string }"""),
            parameter("X-Filter", "header", """{ "type": "object", "additionalProperties": $integer }"""),
            parameter("labels", "query", $$"""{ "$ref": "#/components/schemas/Labels" }"""),
        )},
        "/items/{ids}": ${get(parameter("ids", "path", array(integer)))},
        "/matrix/{ids}": ${get(parameter("ids", "path", array(integer), """, "style": "matrix", "explode": true"""))},
        "/forms": { "post": {
          "requestBody": { "required": true, "content": { "application/x-www-form-urlencoded": {
            "schema": { "type": "object", "properties": {
              "tags": ${array(string)},
              "counts": ${array(count)},
              "statuses": ${array(status)},
              "joined": ${array(integer)}
            } },
            "encoding": { "joined": { "style": "form", "explode": false } }
          } } },
          "responses": { "204": { "description": "ok" } } } }
      },
      "components": { "schemas": {
        "Status": ${spelling.nullable("string", """, "enum": ["open", "closed"]""")},
        "Count": $integer,
        "Labels": ${array(string)}
      } }
    }
    """.trimIndent()
}
