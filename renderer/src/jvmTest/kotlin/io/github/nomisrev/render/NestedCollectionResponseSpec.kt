package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains

/**
 * A response that is an array of arrays, or of maps, of an inline object or enum keeps every level between the array
 * and the item: `[[{"a":"x"}]]` is a `List<List<Item>>`. The item was found through every level and the type was rebuilt
 * as one `List` around it, so the response did not decode. `NestedCollectionResponseRuntimeTest` decodes the responses.
 *
 * - `/arrays`: an array of arrays of an inline object.
 * - `/maps`: an array of maps of an inline object.
 * - `/enums`: an array of arrays of arrays of an inline enum.
 * - `/sealed`: an array of arrays of an inline object next to a `default` response, a case of the sealed response.
 */
val nestedCollectionResponseSpec by testSuite {
    renderSpec(nestedCollectionResponseDocument, "client/nested-collection-response") { apiTree, config ->
        apiTree.render(config)
    }

    test("every level between the array and its inline item is in the type of the response") {
        val result = OpenAPI.fromJson(nestedCollectionResponseDocument).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
        )
        val code = result.files.joinToString("\n") { it.toString() }
        assertContains(code, "invoke(): List<List<Item>>")
        assertContains(code, "invoke(): List<Map<String, Value>>")
        assertContains(code, "invoke(): List<List<List<Item>>>")
        assertContains(code, "val `value`: List<List<Item>>")
    }
}

private const val InlineObject = """{ "type": "object", "properties": { "a": { "type": "string" } } }"""

private fun arrayOf(items: String, responses: String = ""): String = """
    { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": {
      "type": "array", "items": $items } } } }$responses } } }
    """.trimIndent()

private val nestedCollectionResponseDocument = """
    {
      "openapi": "3.1.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/arrays": ${arrayOf("""{ "type": "array", "items": $InlineObject }""")},
        "/maps": ${arrayOf("""{ "type": "object", "additionalProperties": $InlineObject }""")},
        "/enums": ${arrayOf("""{ "type": "array", "items": { "type": "array", "items": { "type": "string", "enum": ["x", "y"] } } }""")},
        "/sealed": ${arrayOf("""{ "type": "array", "items": $InlineObject }""", """, "default": { "description": "error" }""")}
      }
    }
    """.trimIndent()
