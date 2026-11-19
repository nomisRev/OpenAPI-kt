package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateWithDiagnostics
import io.github.nomisrev.openapi.parser.DocumentFormat
import io.github.nomisrev.openapi.parser.OpenAPI
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The enum of JSON values (`JsonPrimitiveEnumSpec`) is generated only for a document read from JSON, as the Gradle
 * plugin decides it: the format of the spec file's extension (`DocumentFormat.ofFileExtension`) is passed to
 * `generateWithDiagnostics`. A `.yaml` / `.yml` document, and one of an unknown format, keeps `Loose` as the value
 * class around `JsonElement`, with a warning: the YAML reading drops quoting.
 */
val jsonPrimitiveEnumFormatSpec by testSuite {
    val json = """
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": { "/h": { "get": { "responses": { "200": { "description": "ok",
            "content": { "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Loose" } } } } } } } },
          "components": { "schemas": { "Loose": { "enum": ["a", 1] } } }
        }
    """.trimIndent()
    val yaml = """
        openapi: 3.1.0
        info: { title: Api, version: 0.0.1 }
        paths:
          /h:
            get:
              responses:
                "200":
                  description: ok
                  content:
                    application/json:
                      schema: { ${'$'}ref: "#/components/schemas/Loose" }
        components:
          schemas:
            Loose: { enum: [a, 1] }
    """.trimIndent()
    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    /** The source of `Loose` and the warnings about it, generated as the Gradle plugin does for [fileName]. */
    suspend fun generate(fileName: String, format: DocumentFormat? = DocumentFormat.ofFileExtension(fileName.substringAfterLast('.'))): Pair<String, List<String>> {
        val text = if (fileName.endsWith(".json")) json else yaml
        val api = if (format == DocumentFormat.Json) OpenAPI.fromJson(text) else OpenAPI.fromYaml(text)
        val result = api.generateWithDiagnostics(config, format = format ?: DocumentFormat.Unknown)
        val loose = result.files.single { it.name == "Loose" }.toString()
        return loose to result.diagnostics.map { it.message }.filter { "Loose" in it && "Kotlin enum" in it }
    }

    test("a .json spec file has the enum of the JSON values, without a warning") {
        val [loose, warnings] = generate("spec.json")
        assertTrue("public enum class Loose(" in loose && "`1`(JsonPrimitive(1))" in loose, loose)
        assertEquals(emptyList(), warnings)
    }

    for (fileName in listOf("spec.yaml", "spec.yml", "spec.YAML")) {
        test("a $fileName spec file keeps Loose as JSON, with a warning") {
            val [loose, warnings] = generate(fileName)
            assertTrue("public value class Loose(" in loose && "JsonElement" in loose, loose)
            assertEquals(1, warnings.size, warnings.toString())
            assertTrue("In a YAML document a quoted member such as '1' cannot be told from the number 1" in warnings.single(), warnings.single())
        }
    }

    test("a document of an unknown format keeps Loose as JSON, with a warning") {
        val [loose, warnings] = generate("spec.json", format = null)
        assertTrue("public value class Loose(" in loose, loose)
        assertTrue("not known to be read from JSON" in warnings.single(), warnings.toString())
    }
}
