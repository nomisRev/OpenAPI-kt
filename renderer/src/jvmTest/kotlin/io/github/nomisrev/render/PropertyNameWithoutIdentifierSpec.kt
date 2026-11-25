package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.GenerationDiagnosticSeverity
import io.github.nomisrev.openapi.GenerationResult
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.renderWithDiagnostics
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A property of a class whose name has no letter or digit (`""`, `...`, `--`, `_`) names nothing in Kotlin
 * (`issues/parameter-name-empty-or-not-an-identifier.md`). By the rule of parameters (`query0`) and of form fields
 * (`field0`) it is `property0`, `property1`, counted over such properties of the class in the order of the document
 * and past a number that a property has by its own name, with a warning, and it is serialized under exactly the name
 * the document gives. `PropertyNameWithoutIdentifierRoundTripTest` decodes and encodes each class.
 *
 * - `OddNames`: `""` (required), `...` and `name`.
 * - `TakenName`: a real `property0` next to `""`, which is `property1`.
 * - `DashNames`: `--` and `_`.
 * - `NestedName`: `...` declares an inline object, the class `Property0`.
 * - `POST /flat`: an inline body with `""`, whose properties are the arguments of the operation (`field0`).
 */
val propertyNameWithoutIdentifierSpec by testSuite {
    renderSpec(propertyNameWithoutIdentifierDocument, "client/property-name-without-identifier") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun result(): GenerationResult =
        OpenAPI.fromJson(propertyNameWithoutIdentifierDocument).toApiTree().renderWithDiagnostics(config)

    fun GenerationResult.code(name: String): String = files.single { it.name == name }.toString()

    /** The constructor parameters of the class [name] of this code: name and `@SerialName`, in order. */
    fun String.properties(name: String): List<String> {
        val body = substringAfter("class $name(").let { it.substring(0, Regex("\n\\s*\\)").find(it)!!.range.first) }
        return Regex("""(?:@SerialName\("([^"]*)"\)\s+)?(?:@\w+(?:\([^)]*\))?\s+)*(?:public )?val (\S+):""")
            .findAll(body)
            .map { match -> match.groupValues[2] + if (match.groups[1] == null) "" else " <- '${match.groupValues[1]}'" }
            .toList()
    }

    test("a property without a letter or digit is property0, under the name of the document on the wire") {
        val result = result()
        assertEquals(listOf("property0 <- ''", "property1 <- '...'", "name"), result.code("OddNames").properties("OddNames"))
        assertEquals(listOf("property0", "property1 <- ''"), result.code("TakenName").properties("TakenName"))
        assertEquals(listOf("property0 <- '--'", "property1 <- '_'"), result.code("DashNames").properties("DashNames"))
        assertEquals(listOf("property0 <- '...'"), result.code("NestedName").properties("NestedName"))
        assertTrue("class Property0(" in result.code("NestedName"), result.code("NestedName"))
    }

    test("each such property is a warning") {
        val result = result()
        fun warning(owner: String, name: String, generated: String) =
            "Class $owner: property '$name' is generated as '$generated': the name has no letter or digit, so the " +
                "property is named 'property' and its position among such properties of the class. It is " +
                "serialized as '$name'."
        assertEquals(
            listOf(
                warning("OddNames", "", "property0"),
                warning("OddNames", "...", "property1"),
                warning("TakenName", "", "property1"),
                warning("DashNames", "--", "property0"),
                warning("DashNames", "_", "property1"),
                warning("NestedName", "...", "property0"),
                warning("Flat.Post.Body", "", "property0"),
                "POST /flat: request body property '' is generated as argument 'field0': the name has no letter or " +
                    "digit, so the argument is named 'field' and its position among such fields of the request body.",
            ).sorted(),
            result.diagnostics.map { it.message }.sorted(),
        )
        assertTrue(result.diagnostics.all { it.severity == GenerationDiagnosticSeverity.Warning })
    }
}

private fun get(schema: String): String =
    """{ "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
      "schema": { "${'$'}ref": "#/components/schemas/$schema" } } } } } } }"""

internal val propertyNameWithoutIdentifierDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "1" },
      "paths": {
        "/odd": ${get("OddNames")},
        "/taken": ${get("TakenName")},
        "/dashes": ${get("DashNames")},
        "/nested": ${get("NestedName")},
        "/flat": { "post": {
          "requestBody": { "required": true, "content": { "application/json": { "schema": { "type": "object",
            "required": ["", "name"],
            "properties": { "": { "type": "string" }, "name": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } } } }
      },
      "components": { "schemas": {
        "OddNames": { "type": "object", "required": [""], "properties": {
          "": { "type": "string" }, "...": { "type": "integer" }, "name": { "type": "string" } } },
        "TakenName": { "type": "object", "properties": {
          "property0": { "type": "string" }, "": { "type": "string" } } },
        "DashNames": { "type": "object", "properties": {
          "--": { "type": "string" }, "_": { "type": "string" } } },
        "NestedName": { "type": "object", "properties": {
          "...": { "type": "object", "properties": { "a": { "type": "string" } } } } }
      } }
    }
""".trimIndent()
