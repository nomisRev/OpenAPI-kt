package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.GenerationDiagnosticSeverity
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateModels
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The `default` of a schema that is one date, date-time or UUID, and of a schema no default is generated for
 * (`issues/enum-default-not-in-enum.md`, "the scalar side"). A default that can be read is generated, as the entries
 * of a list default are (`LocalDate.parse("2020-01-31")`); one that cannot is ignored with a warning, never without
 * one. `ScalarDefaultRuntimeTest` sends the requests and reads the class through its serializer.
 *
 * - `GET /events`: the query parameters `day` (a date), `at` (a date-time) and `id` (a UUID) with a default, `leap`
 *   with a day that does not exist, and the header `trace` (a UUID) with a default.
 * - `Event`, the body of `POST /events` and the response of `GET /events/last`: the same as optional properties,
 *   `start`, a required date with a default, `end`, a nullable date-time with a default, and `leap`. `origin` (an
 *   inline object), `labels` (a map) and `meta` (a value of any type) have a default that is not generated: a
 *   warning each.
 */
val scalarDefaultSpec by testSuite {
    renderSpec(scalarDefaultDocument, "client/scalar-default") { apiTree, config -> apiTree.render(config) }

    test("a required date has its schema default in the Kotlin constructor") {
        val config = RenderConfig(modelPackage = "test", apiPackage = "test", targets = setOf(KmpTarget.JVM))
        val event = OpenAPI.fromJson(scalarDefaultDocument).toApiTree().generateModels(config).single { it.name == "Event" }
        assertContains(event.toString(), """val start: LocalDate = LocalDate.parse("2020-01-31")""")
    }

    test("a default that is not generated is reported, and one that is generated is not") {
        val result = OpenAPI.fromJson(scalarDefaultDocument).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test", apiPackage = "test", targets = setOf(KmpTarget.JVM))
        )
        assertEquals(
            listOf(
                "Default value \"2021-02-29\" at GET /events.RouteParam(name=leap) is ignored: it cannot be read as " +
                    "the type of its schema, date.",
                "Default value \"2021-02-29\" at Event.leap is ignored: it cannot be read as the type of its schema, date.",
                "Default value {\"x\":1} at Event.origin is ignored: no default is generated for an object.",
                "Default value {\"a\":1} at Event.labels is ignored: no default is generated for a map.",
                "Default value {} at Event.meta is ignored: no default is generated for a value of any type.",
            ).sorted(),
            result.diagnostics.map { it.message }.sorted(),
        )
        assertTrue(result.diagnostics.all { it.severity == GenerationDiagnosticSeverity.Warning })
        val code = result.files.joinToString("\n") { it.toString() }
        assertTrue("day: LocalDate? = LocalDate.parse(\"2020-01-31\")" in code, code)
        assertTrue("at: Instant? = Instant.parse(\"2020-01-31T10:00:00Z\")" in code, code)
        assertTrue("id: Uuid? = Uuid.parse(\"123e4567-e89b-12d3-a456-426614174000\")" in code, code)
        assertTrue("leap: LocalDate? = null" in code, code)
    }
}

private const val Day = """{ "type": "string", "format": "date", "default": "2020-01-31" }"""
private const val At = """{ "type": "string", "format": "date-time", "default": "2020-01-31T10:00:00Z" }"""
private const val Id = """{ "type": "string", "format": "uuid", "default": "123e4567-e89b-12d3-a456-426614174000" }"""
private const val Leap = """{ "type": "string", "format": "date", "default": "2021-02-29" }"""

private fun parameter(name: String, schema: String, location: String = "query"): String =
    """{ "in": "$location", "name": "$name", "schema": $schema }"""

private const val EventRef = """{ "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Event" } } }"""

internal val scalarDefaultDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "1" },
      "paths": {
        "/settings": { "get": { "responses": { "200": { "description": "ok", "content": {
          "application/json": { "schema": { "${'$'}ref": "#/components/schemas/SettingsModel" } }
        } } } } },
        "/events": {
          "get": {
            "parameters": [
              ${parameter("day", Day)}, ${parameter("at", At)}, ${parameter("id", Id)}, ${parameter("leap", Leap)},
              ${parameter("trace", Id, "header")}
            ],
            "responses": { "204": { "description": "ok" } } },
          "post": {
            "requestBody": { "required": true, "content": $EventRef },
            "responses": { "204": { "description": "ok" } } } },
        "/events/last": { "get": { "responses": { "200": { "description": "ok", "content": $EventRef } } } }
      },
      "components": { "schemas": {
        "CountChoice": { "anyOf": [{ "type": "string" }, { "type": "integer" }], "default": -9223372036854775808 },
        "SettingsModel": { "type": "object", "required": ["value", "count", "quoted", "minimum"], "properties": {
          "value": { "oneOf": [{ "type": "string" }, { "type": "integer" }], "default": "x" },
          "count": { "${'$'}ref": "#/components/schemas/CountChoice" },
          "minimum": { "type": "integer", "format": "int64", "default": -9223372036854775808 },
          "quoted": { "nullable": true, "oneOf": [{ "type": "string" }, { "type": "integer" }], "default": "1" }
        } },
        "Event": { "type": "object", "required": ["start"], "properties": {
          "day": $Day, "at": $At, "id": $Id,
          "start": $Day,
          "end": { "type": "string", "format": "date-time", "nullable": true, "default": "2020-02-01T00:00:00Z" },
          "leap": $Leap,
          "origin": { "type": "object", "properties": { "x": { "type": "integer" } }, "default": { "x": 1 } },
          "labels": { "type": "object", "additionalProperties": { "type": "integer" }, "default": { "a": 1 } },
          "meta": { "type": "object", "default": {} }
        } }
      } }
    }
""".trimIndent()
