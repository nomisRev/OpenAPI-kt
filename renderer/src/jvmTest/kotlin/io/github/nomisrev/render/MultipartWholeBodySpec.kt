package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.OperationNotGeneratedCategory
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.renderWithDiagnostics
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

val multipartWholeBodySpec by testSuite {
    val schemas = mapOf(
        "string" to """{"type":"string"}""",
        "array" to """{"type":"array","items":{"type":"string"}}""",
        "map" to """{"type":"object","additionalProperties":{"type":"string"}}""",
        "union" to """{"oneOf":[{"type":"string"},{"type":"integer"}]}""",
    )
    for ([shape, schema] in schemas) {
        test("report a whole-body $shape and preserve the JSON alternative") {
            val part = """"multipart/form-data":{"schema":$schema}"""
            val json = """"application/json":{"schema":{"type":"string"}}"""
            fun post(content: String) = """
              {"post":{"requestBody":{"required":true,"content":{$content}},"responses":{"204":{"description":"ok"}}}}
            """
            val document = """{"openapi":"3.0.3","info":{"title":"Api","version":"1"},
                "paths":{"/alone":${post(part)},"/mixed":${post("$part,$json")}}}"""
            val result = OpenAPI.fromJson(document).toApiTree().renderWithDiagnostics(RenderConfig())
            val diagnostics = result.diagnostics.filter { "multipart/form-data" in it.message }
            assertEquals(2, diagnostics.size)
            val omitted = diagnostics.single { "/alone" in it.message }
            assertEquals(OperationNotGeneratedCategory, omitted.category)
            assertContains(omitted.message, "body without named multipart parts (schema: $shape)")
            assertContains(diagnostics.single { "/mixed" in it.message }.message, "Skipping unsupported multipart body")
            assertFalse(result.files.any { it.name == "Alone" })
            val mixed = result.files.single { it.name == "Mixed" }.toString()
            assertContains(mixed, "setBody(")
            assertFalse("MultiPart.FormData" in mixed || "Post.Body" in mixed)
        }
    }
}
