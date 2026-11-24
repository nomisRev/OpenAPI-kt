package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.response.media.type.findings.Api
import io.github.nomisrev.render.test.client.response.media.type.findings.NotFound
import io.github.nomisrev.render.test.client.response.media.type.findings.Pet
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.KotlinxSerializationConverter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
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
            install(ContentNegotiation) {
                json()
                // No format of this media type is on the test classpath: its integer is read as the JSON it also is.
                register(ContentType("application", "text-plain"), KotlinxSerializationConverter(Json))
            }
        })

    /** The media types the one request accepted, in the order they were sent: those of the method, then those of the client. */
    private fun accept(): List<String> = accepted.single().flatMap { it.split(",") }.map { it.trim() }.also { accepted.clear() }

    @Test
    fun theRangeOfEveryMediaTypeIsReadAsTheBytesItDeclares(): Unit = runBlocking {
        assertContentEquals("%PDF".encodeToByteArray(), api("application/pdf", "%PDF").jsonThenAny.get.any())
        assertEquals("*/*", accept().first())

        assertEquals(Pet("Rex"), api("application/json", """{"name":"Rex"}""").jsonThenAny.get.json())
        assertEquals("application/json", accept().first())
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

    @Test
    fun theMethodsOfTwoMediaTypesWithOneNameEachAcceptTheirOwn(): Unit = runBlocking {
        assertEquals("a", api("text/plain", "a").sameName.get.textPlain())
        assertEquals("text/plain", accept().first())

        assertEquals(7L, api("application/text-plain", "7").sameName.get.textPlain2())
        assertEquals("application/text-plain", accept().first())
    }

    @Test
    fun theMethodsNamedLikeAMemberOfAnyAcceptTheirMediaType(): Unit = runBlocking {
        assertContentEquals(byteArrayOf(1, 2), api("application/hash-code", "\u0001\u0002").membersOfAny.get.hashCode2())
        assertEquals("application/hash-code", accept().first())

        assertEquals("text", api("application/to-string", "text").membersOfAny.get.toString2())
        assertEquals("application/to-string", accept().first())
    }
}
