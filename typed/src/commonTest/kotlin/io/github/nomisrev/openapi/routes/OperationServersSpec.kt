package io.github.nomisrev.openapi.routes

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.registry.Registry
import io.ktor.http.HttpMethod
import kotlin.test.assertEquals

val operationServersSpec by testSuite {
    test("operation servers take precedence over a referenced path item's servers") {
        val api = OpenAPI.fromJson(
            $$"""
            {
              "openapi": "3.1.0", "info":{"title":"Api","version":"1"},
              "servers":[{"url":"https://root.example.com"}],
              "paths":{"/assets":{"$ref":"#/components/pathItems/Assets"}},
              "components":{"pathItems":{"Assets":{
                "servers":[{"url":"https://files.example.com"}],
                "get":{"responses":{"204":{"description":"ok"}}},
                "post":{"servers":[{"url":"https://uploads.example.com"}],"responses":{"204":{"description":"ok"}}}
              }}}
            }
            """.trimIndent(),
        )
        val routes = Registry(api).use { registry -> with(registry) { api.toRoutes() } }.associateBy { it.method }
        assertEquals("https://files.example.com", routes.getValue(HttpMethod.Get).servers.single().url)
        assertEquals("https://uploads.example.com", routes.getValue(HttpMethod.Post).servers.single().url)
    }
}
