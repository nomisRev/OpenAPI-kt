package io.github.nomisrev.openapi.routes

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.Parameter
import io.github.nomisrev.openapi.registry.Registry
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A parameter is unique by name and location, and an operation's parameter overrides the path item's parameter of the
 * same name and location. HTTP header names are case-insensitive (RFC 9110 §5.1), so `X-Amz-Content-Sha256` of the
 * path item and `x-amz-content-sha256` of the operation (amazonaws.com:codeartifact) are one header: generating both
 * sends the header twice. Query, path and cookie names are case-sensitive.
 */
val headerParameterCaseSpec by testSuite {
    class Routed(val route: Route, val warnings: List<String>)

    suspend fun routed(operationParameters: String, pathParameters: String = "[]"): Routed {
        val api = OpenAPI.fromJson(document(operationParameters, pathParameters))
        return Registry(api).use { registry ->
            val route = with(registry) { api.toRoutes() }.single()
            Routed(route, registry.warnings())
        }
    }

    fun parameter(name: String, input: String, required: Boolean = false) =
        """{ "name": "$name", "in": "$input", "required": $required, "schema": { "type": "string" } }"""

    fun Route.inputs(): List<Triple<String, Parameter.Input, Boolean>> =
        parameters.map { Triple(it.name, it.input, it.isRequired) }

    test("an operation's header parameter overrides the path item's header of another case") {
        val routed = routed(
            operationParameters = "[${parameter("x-amz-content-sha256", "header", required = true)}]",
            pathParameters = "[${parameter("X-Amz-Content-Sha256", "header")}]",
        )
        assertEquals(listOf(Triple("x-amz-content-sha256", Parameter.Input.Header, true)), routed.route.inputs())
        assertTrue(routed.warnings.any { "X-Amz-Content-Sha256" in it && "one header" in it }, routed.warnings.toString())
    }

    test("two header parameters of an operation that differ only in case are one header, with a warning") {
        val routed = routed("[${parameter("X-Request-Id", "header")}, ${parameter("x-request-id", "header", required = true)}]")
        assertEquals(listOf(Triple("x-request-id", Parameter.Input.Header, true)), routed.route.inputs())
        assertTrue(routed.warnings.any { "X-Request-Id" in it && "x-request-id" in it }, routed.warnings.toString())
    }

    test("query parameters that differ only in case are two parameters") {
        val routed = routed(
            operationParameters = "[${parameter("filter", "query")}]",
            pathParameters = "[${parameter("Filter", "query")}]",
        )
        assertEquals(
            listOf(Triple("Filter", Parameter.Input.Query, false), Triple("filter", Parameter.Input.Query, false)),
            routed.route.inputs(),
        )
    }
}

private fun document(operationParameters: String, pathParameters: String): String = """
{
  "openapi": "3.1.0",
  "info": { "title": "Api", "version": "0.0.1" },
  "paths": {
    "/uploads": {
      "parameters": $pathParameters,
      "put": {
        "parameters": $operationParameters,
        "responses": { "204": { "description": "No Content" } }
      }
    }
  }
}
""".trimIndent()
