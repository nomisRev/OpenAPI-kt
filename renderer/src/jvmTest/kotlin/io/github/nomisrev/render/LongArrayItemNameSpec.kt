package io.github.nomisrev.render

import com.squareup.kotlinpoet.TypeSpec
import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals

/**
 * The inline object of the items of a response array was named from its properties (`IdAndName`). Joined, the names
 * of many properties are longer than the name of a file can be (255 bytes), and the class is a class file:
 * discourse.local and formapi.io did not compile. The item of a response array has the fixed name `Item` now
 * (`ResponseCollectionElementSpec`), however many properties it has. `LongArrayItemNameRuntimeTest` decodes the
 * response.
 *
 * - `/few`: two properties.
 * - `/many`: thirty properties.
 */
val longArrayItemNameSpec by testSuite {
    renderSpec(longArrayItemNameDocument, "client/long-array-item-name") { apiTree, config -> apiTree.render(config) }

    test("no class is named from so many properties that its class file cannot be written") {
        val result = OpenAPI.fromJson(longArrayItemNameDocument).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
        )
        fun TypeSpec.names(): List<String> = listOfNotNull(name) + typeSpecs.flatMap { it.names() }
        val names = result.files.flatMap { file -> file.members.filterIsInstance<TypeSpec>().flatMap { it.names() } }
        assertEquals(emptyList(), names.filter { it.length >= 90 })
        assertEquals(emptyList(), names.filter { "And" in it })
        assertEquals(listOf("Item", "Item"), names.filter { it.startsWith("Item") })
    }
}

private val manyProperties = (1..30).joinToString(", ") { """"property_number_$it": { "type": "integer" }""" }

private fun arrayOf(properties: String): String = """
    { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": {
      "type": "array", "items": { "type": "object", "properties": { $properties } } } } } } } } }
    """.trimIndent()

private val longArrayItemNameDocument = """
    {
      "openapi": "3.1.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/few": ${arrayOf(""""id": { "type": "integer" }, "name": { "type": "string" }""")},
        "/many": ${arrayOf(manyProperties)}
      }
    }
    """.trimIndent()
