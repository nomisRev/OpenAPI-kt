package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.binary.json.Api
import io.github.nomisrev.render.test.client.binary.json.WindJson
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

class BinaryJsonRuntimeTest {
    @Test
    fun generatedOperationRoundTripsStringAndArrayFields() = runBlocking {
        for ([images, json] in listOf(
            WindJson.Images.CaseString("NE") to "\"NE\"",
            WindJson.Images.CaseStrings(listOf("NE", "SW")) to "[\"NE\",\"SW\"]",
            WindJson.Images.CaseStrings(emptyList()) to "[]",
        )) {
            val expected = """{"dir":"NE","images":$json}"""
            val engine = MockEngine { request ->
                assertEquals(Json.parseToJsonElement(expected), Json.parseToJsonElement(request.body.toByteArray().decodeToString()))
                respond(expected, headers = headersOf(HttpHeaders.ContentType, "application/json"))
            }
            Api(HttpClient(engine) { install(ContentNegotiation) { json() } }).use { api ->
                val wind = WindJson("NE", images)
                assertEquals(wind, api.forecast.post.json(wind))
            }
        }
    }
}
