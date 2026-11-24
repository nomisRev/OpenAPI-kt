package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.response.media.type.findings.Api
import io.github.nomisrev.render.test.client.response.media.type.findings.NotFound
import io.github.nomisrev.render.test.client.response.media.type.findings.Pet
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/** Runtime check for the `client/response-media-type-findings` golden (`ResponseMediaTypeFindingsSpec`). */
class ResponseMediaTypeFindingsRuntimeTest {
    /** The values of every `Accept` header of the requests that were sent. */
    private val accepted = mutableListOf<List<String>>()

    /** An api whose every request is answered with [body] as [contentType]. */
    private fun api(contentType: String, body: String, status: HttpStatusCode = HttpStatusCode.OK): Api =
        Api(HttpClient(MockEngine { request ->
            accepted += request.headers.getAll(HttpHeaders.Accept).orEmpty()
            respond(body, status, headersOf(HttpHeaders.ContentType, contentType))
        }) {
            install(ContentNegotiation) { json() }
        })

    /** The media types the one request accepted, in the order they were sent. */
    private fun accept(): List<String> = accepted.single().flatMap { it.split(",") }.map { it.trim() }.also { accepted.clear() }

    @Test
    fun theRangeOfEveryMediaTypeIsReadAsTheBytesItDeclares(): Unit = runBlocking {
        assertContentEquals("%PDF".encodeToByteArray(), api("application/pdf", "%PDF").jsonThenAny.get.any())
        assertEquals("*/*", accept().first())

        assertEquals(Pet("Rex"), api("application/json", """{"name":"Rex"}""").jsonThenAny.get.json())
        assertEquals(listOf("application/json"), accept())
    }

    @Test
    fun theCaseOfAStatusWithTwoMediaTypesHoldsTheBodyOfEither(): Unit = runBlocking {
        for (contentType in listOf("application/json", "application/problem+json")) {
            assertEquals(
                NotFound.Get.Response.NotFound(NotFound.Get.Response.NotFoundBody("gone")),
                api(contentType, """{"message":"gone"}""", HttpStatusCode.NotFound).notFound.get(),
            )
        }
        assertEquals(NotFound.Get.Response.Ok(Pet("Rex")), api("application/json", """{"name":"Rex"}""").notFound.get())
    }
}
