package io.github.nomisrev.openapi.routes

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.registry.Registry
import io.ktor.http.ContentType
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * A `null` item of an array, or `null` value of a map, has no serialization in a query, header, cookie or path
 * parameter or a form field: `form`, `simple`, `label`, `matrix` and the delimited styles (OpenAPI 3.1.1, 4.8.12.4,
 * RFC 6570) define no token for it. Such a parameter keeps the nullable items its schema declares, the client leaves
 * a `null` item out of the request as it leaves out a `null` parameter, and a warning names the parameter, instead of
 * failing the whole document (`issues/query-array-nullable-items-refused.md`).
 */
val NullableItemParameterSpec by testSuite {
    class Result(val routes: List<Route>, val warnings: List<String>)

    suspend fun generate(document: String): Result {
        val api = OpenAPI.fromJson(document)
        return Registry(api).use { registry ->
            with(registry) { Result(api.toRoutes(), registry.warnings()) }
        }
    }

    fun document(version: String, parameter: String?, formField: String? = null): String {
        val path = if (parameter != null && """"in": "path"""" in parameter) "/items/{p}" else "/items"
        val operation = if (parameter != null) {
            """"get": { "parameters": [$parameter], "responses": { "204": { "description": "ok" } } }"""
        } else {
            """"post": { "requestBody": { "required": true, "content": { "application/x-www-form-urlencoded": {
                 "schema": { "type": "object", "properties": { "field": $formField } } } } },
               "responses": { "204": { "description": "ok" } } }"""
        }
        return """
        {
          "openapi": "$version",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": { "${if (parameter != null) path else "/forms"}": { $operation } },
          "components": { "schemas": {
            "Status": { "type": "string", "nullable": true, "enum": ["open", "closed"] },
            "Count": { "type": ["integer", "null"] },
            "Tags": { "type": "array", "items": { "type": "string", "nullable": true } }
          } }
        }
        """.trimIndent()
    }

    fun parameter(location: String, schema: String, extra: String = "") =
        """{ "name": "p", "in": "$location", "required": true, "schema": $schema$extra }"""

    fun array(items: String) = """{ "type": "array", "items": $items }"""

    // The nullable items, spelled as 3.0 (`nullable: true`) or 3.1 (a type array), next to the same non-null items.
    data class Items(val label: String, val version: String, val nullable: String, val nonNull: String)

    val items = listOf(
        Items("3.0 nullable string", "3.0.3", """{ "type": "string", "nullable": true }""", """{ "type": "string" }"""),
        Items("3.1 integer or null", "3.1.0", """{ "type": ["integer", "null"] }""", """{ "type": "integer" }"""),
        Items(
            "3.0 inline nullable enum", "3.0.3",
            """{ "type": "string", "nullable": true, "enum": ["a", "b"] }""",
            """{ "type": "string", "enum": ["a", "b"] }""",
        ),
        Items("3.0 \$ref to a nullable enum", "3.0.3", $$"""{ "$ref": "#/components/schemas/Status" }""", "-"),
        Items("3.1 \$ref to a nullable integer", "3.1.0", $$"""{ "$ref": "#/components/schemas/Count" }""", "-"),
    )

    // Every location and style the client generates for an array.
    val placements = listOf(
        "query" to "",
        "query" to """, "explode": false""",
        "query" to """, "style": "spaceDelimited"""",
        "query" to """, "style": "pipeDelimited"""",
        "header" to "",
        "cookie" to "",
        "path" to "",
        "path" to """, "style": "label"""",
        "path" to """, "style": "matrix", "explode": true""",
    )

    for (item in items) {
        for ([location, extra] in placements) {
            val description = "a $location array$extra of ${item.label} items"
            test("$description keeps its nullable items, with a warning") {
                val result = generate(document(item.version, parameter(location, array(item.nullable), extra)))
                val input = result.routes.single().parameters.single { it.name == "p" }
                assertEquals(true, input.isSupported, input.toString())
                val collection = assertIs<Model.Collection>(input.type)
                assertEquals(true, collection.inner.isNullable, collection.toString())
                val path = if (location == "path") "/items/{p}" else "/items"
                assertEquals(
                    listOf(
                        "GET $path parameter p: items are nullable, but a null item has no defined serialization in " +
                            "a $location; null items are left out of the request."
                    ),
                    result.warnings,
                )
                if (item.nonNull != "-") {
                    val nonNull = generate(document(item.version, parameter(location, array(item.nonNull), extra)))
                    assertEquals(emptyList(), nonNull.warnings)
                }
            }
        }

        test("a query map of ${item.label} values keeps its nullable values, with a warning") {
            val map = """{ "type": "object", "additionalProperties": ${item.nullable} }"""
            val result = generate(document(item.version, parameter("query", map)))
            val input = result.routes.single().parameters.single { it.name == "p" }
            assertEquals(true, input.isSupported, input.toString())
            assertEquals(true, assertIs<Model.Dictionary>(input.type).inner.isNullable, input.type.toString())
            assertEquals(
                listOf(
                    "GET /items parameter p: values are nullable, but a null value has no defined serialization in " +
                        "a query; null values are left out of the request."
                ),
                result.warnings,
            )
        }

        test("a form array field of ${item.label} items keeps its nullable items, with a warning") {
            val result = generate(document(item.version, parameter = null, formField = array(item.nullable)))
            val form = assertIs<Route.Body.FormUrlEncoded>(
                result.routes.single().body!!.types.getValue(ContentType.Application.FormUrlEncoded)
            )
            assertEquals(true, form.isSupported, form.unsupportedFields.toString())
            val field = assertIs<Model.Collection>(form.parameters.single { it.name == "field" }.type)
            assertEquals(true, field.inner.isNullable, field.toString())
            assertEquals(
                listOf(
                    "POST /forms form field field: items are nullable, but a null item has no defined serialization " +
                        "in a form; null items are left out of the request."
                ),
                result.warnings,
            )
        }
    }

    test("a query array of nullable objects stays unsupported, without the warning") {
        val obj = """{ "type": "object", "nullable": true, "properties": { "a": { "type": "string" } } }"""
        val result = generate(document("3.0.3", parameter("query", array(obj))))
        assertEquals(false, result.routes.single().parameters.single { it.name == "p" }.isSupported)
        assertEquals(emptyList(), result.warnings)
    }

    test("a query array of non-null items has no warning") {
        val result = generate(document("3.0.3", parameter("query", array("""{ "type": "string" }"""))))
        assertEquals(true, result.routes.single().parameters.single { it.name == "p" }.isSupported)
        assertEquals(emptyList(), result.warnings)
    }

    test("a query parameter of a named array component of nullable items is supported, with the warning") {
        val result = generate(document("3.0.3", parameter("query", $$"""{ "$ref": "#/components/schemas/Tags" }""")))
        assertEquals(true, result.routes.single().parameters.single { it.name == "p" }.isSupported)
        assertEquals(
            listOf(
                "GET /items parameter p: items are nullable, but a null item has no defined serialization in a query; " +
                    "null items are left out of the request."
            ),
            result.warnings,
        )
    }
}
