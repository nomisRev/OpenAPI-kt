package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A `.yaml` spec file, read as the Gradle plugin reads it (`OpenAPI.fromYaml`, then `generateWithDiagnostics`), keeps
 * the quoting of its scalars: `'1'` is the string 1 and `1` the number, so it generates the same client as the same
 * document in JSON. An untyped enum of mixed JSON values is the enum of its JSON values; an untyped enum of quoted
 * numbers is a string enum.
 */
val yamlScalarStyleRenderSpec by testSuite {
    val yaml = """
        openapi: 3.1.0
        info: { title: Api, version: '0.0.1' }
        paths:
          /h:
            get:
              parameters:
                - { name: limit, in: query, required: true, schema: { type: integer, default: '5' } }
                - { name: code, in: query, required: true, schema: { type: string, default: '5' } }
              responses:
                '200':
                  description: ok
                  content:
                    application/json:
                      schema: { ${'$'}ref: "#/components/schemas/Holder" }
        components:
          schemas:
            Loose: { enum: [a, 1] }
            Quoted: { enum: ['1', 1, "true", true] }
            Codes: { enum: ['1', '2'] }
            Numbers: { enum: [1, 2] }
            Holder:
              type: object
              properties:
                loose: { ${'$'}ref: "#/components/schemas/Loose" }
                quoted: { ${'$'}ref: "#/components/schemas/Quoted" }
                codes: { ${'$'}ref: "#/components/schemas/Codes" }
                numbers: { ${'$'}ref: "#/components/schemas/Numbers" }
    """.trimIndent()
    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun generate(api: OpenAPI): Pair<Map<String, String>, List<String>> {
        val result = api.generateWithDiagnostics(config)
        return result.files.associate { it.name to it.toString() } to result.diagnostics.map { it.message }
    }

    test("an untyped enum of mixed JSON values in a .yaml spec is the enum of its JSON values, without a warning") {
        val [files, warnings] = generate(OpenAPI.fromYaml(yaml))
        val loose = files.getValue("Loose")
        assertTrue("public enum class Loose(" in loose && "A(JsonPrimitive(\"a\"))" in loose && "`1`(JsonPrimitive(1))" in loose, loose)
        val quoted = files.getValue("Quoted")
        assertTrue(
            "`1String`(JsonPrimitive(\"1\"))" in quoted && "`1`(JsonPrimitive(1))" in quoted &&
                "TrueString(JsonPrimitive(\"true\"))" in quoted && "True(JsonPrimitive(true))" in quoted,
            quoted,
        )
        assertEquals(emptyList(), warnings.filter { "Kotlin enum" in it })
    }

    test("an untyped enum of quoted numbers in a .yaml spec is a string enum, of plain numbers an integer enum") {
        val [files, _] = generate(OpenAPI.fromYaml(yaml))
        val codes = files.getValue("Codes")
        assertTrue("public enum class Codes {" in codes && "JsonPrimitive" !in codes, codes)
        val numbers = files.getValue("Numbers")
        assertTrue("public enum class Numbers(" in numbers && "encodeLong" in numbers, numbers)
    }

    test("a quoted default in a .yaml spec is read as the declared type, with a warning only for the integer") {
        val [files, warnings] = generate(OpenAPI.fromYaml(yaml))
        val operation = files.values.single { "limit:" in it }
        assertTrue("limit: Long = 5L" in operation && "code: String = \"5\"" in operation, operation)
        assertEquals(
            listOf("Default value \"5\" at GET /h.RouteParam(name=limit) is a string; read as the integer 5 because the schema declares type integer."),
            warnings.filter { it.startsWith("Default value") },
        )
    }

    test("a .yaml spec generates the same client as the same document in JSON") {
        val fromYaml = generate(OpenAPI.fromYaml(yaml))
        val json = """
            {
              "openapi": "3.1.0",
              "info": { "title": "Api", "version": "0.0.1" },
              "paths": { "/h": { "get": {
                "parameters": [
                  { "name": "limit", "in": "query", "required": true, "schema": { "type": "integer", "default": "5" } },
                  { "name": "code", "in": "query", "required": true, "schema": { "type": "string", "default": "5" } }
                ],
                "responses": { "200": { "description": "ok",
                  "content": { "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Holder" } } } } } } } },
              "components": { "schemas": {
                "Loose": { "enum": ["a", 1] },
                "Quoted": { "enum": ["1", 1, "true", true] },
                "Codes": { "enum": ["1", "2"] },
                "Numbers": { "enum": [1, 2] },
                "Holder": { "type": "object", "properties": {
                  "loose": { "${'$'}ref": "#/components/schemas/Loose" },
                  "quoted": { "${'$'}ref": "#/components/schemas/Quoted" },
                  "codes": { "${'$'}ref": "#/components/schemas/Codes" },
                  "numbers": { "${'$'}ref": "#/components/schemas/Numbers" } } } } }
            }
        """.trimIndent()
        val fromJson = generate(OpenAPI.fromJson(json))
        assertEquals(fromJson, fromYaml)
    }
}
