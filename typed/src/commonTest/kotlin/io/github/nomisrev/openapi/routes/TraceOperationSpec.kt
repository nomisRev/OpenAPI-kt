package io.github.nomisrev.openapi.routes

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.registry.Registry
import io.ktor.http.HttpMethod
import kotlin.test.assertEquals

/**
 * The `trace` field of a Path Item is the HTTP method `TRACE`. Method tokens are case-sensitive, so the route carries
 * `HttpMethod.Trace` (`TRACE`), like `get` carries `HttpMethod.Get` (`GET`), and not a method named `Trace`.
 */
val TraceOperationSpec by testSuite {
    test("a trace operation is a route with the method TRACE") {
        val api = OpenAPI.fromJson(
            """
            {
              "openapi": "3.0.3",
              "info": { "title": "trace", "version": "1" },
              "paths": {
                "/anything": {
                  "get": { "responses": { "200": { "description": "ok" } } },
                  "trace": { "responses": { "200": { "description": "ok" } } }
                }
              }
            }
            """.trimIndent()
        )
        val routes = Registry(api).use { registry -> with(registry) { api.toRoutes() } }
        assertEquals(listOf(HttpMethod.Get, HttpMethod.Trace), routes.map { it.method })
        assertEquals(listOf("GET", "TRACE"), routes.map { it.method.value })
    }
}
