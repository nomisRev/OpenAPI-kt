package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.Parameter
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.routes.toRoutes
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The null type (`type: "null"`, OpenAPI 3.1) is a type like any other, whose only value is `null`
 * (`issues/null-type-schema-crash.md`): a property, an array item or a body of it is the null model
 * ([Model.FreeFormJson.isNull], a `JsonNull`), written as `type: "null"`, as `type: ["null"]` or as a `$ref` to such
 * a component, which declares no class. Next to a `oneOf` / `anyOf` it still applies: with a branch that admits `null`
 * the only value is `null`; without one no value is valid, which is an error that names the schema, not a repair
 * (vercel.com writes `{type: "null", oneOf: [string, number]}` for "string, number or null"). A parameter of the
 * null type has no value to send: it is left out with a warning, and a path parameter, which the URL needs, is an
 * error.
 */
val NullTypeSpec by testSuite {
    class Result(val routes: List<Route>, val warnings: List<String>)

    suspend fun generate(value: String, parameter: String? = null, path: String = "/things"): Result {
        val api = OpenAPI.fromJson(
            $$"""
            {
              "openapi": "3.1.0",
              "info": { "title": "Api", "version": "0.0.1" },
              "paths": {
                "$$path": {
                  "get": {
                    "parameters": [$${parameter ?: ""}],
                    "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": {
                      "type": "object",
                      "required": ["value"],
                      "properties": { "value": $$value, "id": { "type": "string" } }
                    } } } } }
                  }
                }
              },
              "components": { "schemas": { "Nothing": { "type": "null", "description": "Always null." } } }
            }
            """.trimIndent()
        )
        return Registry(api).use { registry -> with(registry) { Result(api.toRoutes(), registry.warnings()) } }
    }

    suspend fun value(schema: String): Model {
        val result = generate(schema)
        assertEquals(emptyList(), result.warnings)
        val response = assertIs<Model.Object>(result.routes.single().returns.responses.values.single().types.values.single())
        return response.properties.getValue("value").model
    }

    fun assertNullModel(model: Model) {
        val json = assertIs<Model.FreeFormJson>(model, model.toString())
        assertTrue(json.isNull, model.toString())
        assertTrue(!json.isNullable, "null is the value of the null type, not the absence of one: $model")
    }

    val string = """{ "type": "string" }"""
    val number = """{ "type": "number" }"""
    val nullType = """{ "type": "null" }"""

    test("type: null is the null model") { assertNullModel(value(nullType)) }

    test("type: [null] is the null model") { assertNullModel(value("""{ "type": ["null"] }""")) }

    test("a \$ref to a component of the null type is the null model, no class") {
        assertNullModel(value($$"""{ "$ref": "#/components/schemas/Nothing" }"""))
    }

    test("an array of the null type is a list of the null model") {
        assertNullModel(assertIs<Model.Collection>(value("""{ "type": "array", "items": $nullType }""")).inner)
    }

    for (keyword in listOf("oneOf", "anyOf")) {
        test("type: null next to a $keyword with a null branch is the null model") {
            assertNullModel(value("""{ "type": "null", "$keyword": [$string, $nullType] }"""))
        }

        test("type: null next to a $keyword without a null branch is an error that names the schema") {
            val failure = assertFailsWith<IllegalStateException> {
                generate("""{ "type": "null", "$keyword": [$string, $number] }""")
            }
            val message = failure.message.orEmpty()
            assertTrue("value" in message && "GET" in message, message)
            assertTrue("""`type: "null"` next to `$keyword`""" in message, message)
            assertTrue("no value is valid" in message, message)
            assertTrue("""{ "type": "null" }""" in message, "the error says how to write it: $message")
            assertTrue("Please report this bug" !in message, message)
        }
    }

    for (location in listOf(Parameter.Input.Query, Parameter.Input.Header, Parameter.Input.Cookie)) {
        test("a ${location.value} parameter of the null type is left out, with a warning") {
            val result = generate(
                string,
                """{ "name": "nothing", "in": "${location.value}", "schema": $nullType },
                   { "name": "limit", "in": "query", "schema": { "type": "integer" } }""",
            )
            assertEquals(listOf("limit"), result.routes.single().parameters.map { it.name })
            val warning = result.warnings.single()
            assertTrue("GET /things" in warning && "'nothing'" in warning, warning)
            assertTrue("left out" in warning, warning)
        }
    }

    test("a \$ref parameter schema of the null type is left out, with a warning") {
        val result = generate(
            string,
            $$"""{ "name": "nothing", "in": "query", "schema": { "$ref": "#/components/schemas/Nothing" } }""",
        )
        assertEquals(emptyList(), result.routes.single().parameters)
        assertTrue("left out" in result.warnings.single(), result.warnings.toString())
    }

    test("a path parameter of the null type is an error: the path cannot be built without it") {
        val failure = assertFailsWith<IllegalStateException> {
            generate(
                string,
                """{ "name": "id", "in": "path", "required": true, "schema": $nullType }""",
                path = "/things/{id}",
            )
        }
        val message = failure.message.orEmpty()
        assertTrue("GET /things/{id}" in message && "'id'" in message, message)
    }
}
