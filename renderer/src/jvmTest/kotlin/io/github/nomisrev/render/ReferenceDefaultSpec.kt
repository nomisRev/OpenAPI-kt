package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertTrue

/**
 * The default of a property or parameter whose type is a component. FastAPI writes it next to an `allOf` of the
 * reference (`{allOf: [{$ref: Sort}], default: "asc"}`), OpenAPI 3.1 next to the reference. Both are generated as the
 * default of that property or parameter, typed as the component.
 */
val referenceDefaultSpec by testSuite {
    suspend fun generate(version: String, sorted: String): Pair<String, List<String>> {
        val apiTree = OpenAPI.fromJson(
            """
            { "openapi": "$version", "info": { "title": "Api", "version": "0.0.1" },
              "paths": { "/items": { "get": {
                "parameters": [{ "in": "header", "name": "X-Order", "required": true, "schema": $sorted }],
                "responses": { "200": { "description": "ok", "content": { "application/json": {
                  "schema": { "${'$'}ref": "#/components/schemas/Page" } } } } } } } },
              "components": { "schemas": {
                "Sort": { "type": "string", "enum": ["asc", "desc"] },
                "Page": { "type": "object", "required": ["sorted", "other"], "properties": {
                  "sorted": $sorted,
                  "other": { "${'$'}ref": "#/components/schemas/Sort" } } } } } }
            """.trimIndent()
        ).toApiTree()
        val config = RenderConfig(modelPackage = "test", apiPackage = "test", targets = setOf(KmpTarget.JVM))
        val code = apiTree.render(config).joinToString("\n") { it.toString() }
        return code to apiTree.generateClientWithDiagnostics(config).diagnostics.map { it.message }
    }

    mapOf(
        "next to an allOf of the reference" to
            ("3.0.3" to """{ "allOf": [{ "${'$'}ref": "#/components/schemas/Sort" }], "default": "desc" }"""),
        "next to the reference" to ("3.1.0" to """{ "${'$'}ref": "#/components/schemas/Sort", "default": "desc" }"""),
    ).forEach { [spelling, document] ->
        test("a default $spelling is the default of the property and of the parameter") {
            val [code, diagnostics] = generate(document.first, document.second)
            assertTrue("val sorted: Sort = Sort.Desc" in code, code)
            assertTrue("val other: Sort," in code, code)
            assertTrue("xOrder: Sort = Sort.Desc" in code, code)
            assertTrue(diagnostics.none { "Default value" in it }, diagnostics.toString())
        }
    }
}
