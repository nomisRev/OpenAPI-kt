package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.operations.not.generated.Api
import io.github.nomisrev.render.test.client.operations.not.generated.Tag
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/operations-not-generated` golden: the operations next to the ones that are not
 * generated are sent as the document declares them, each with its method, path, query and body.
 */
class OperationsNotGeneratedRuntimeTest {
    private class Recorded(val method: String, val url: String, val contentType: String?, val body: String?)

    private val requests = mutableListOf<Recorded>()
    private var response: Pair<HttpStatusCode, String> = HttpStatusCode.NoContent to ""

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += Recorded(
                method = request.method.value,
                url = request.url.encodedPathAndQuery,
                contentType = request.body.contentType?.withoutParameters()?.toString(),
                body = if (request.body is OutgoingContent.NoContent) null else request.body.toByteArray().decodeToString(),
            )
            respond(response.second, response.first, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun request(): Recorded = requests.single().also { requests.clear() }

    @Test
    fun theOperationNextToOneThatIsNotGeneratedIsSent(): Unit = runBlocking {
        api.tags.post(Tag(key = "env", value = "prod"))
        request().let {
            assertEquals("POST", it.method)
            assertEquals("/tags", it.url)
            assertEquals("application/json", it.contentType)
            assertEquals("""{"Key":"env","Value":"prod"}""", it.body)
        }
    }

    @Test
    fun theOperationsOfTheOtherPathsAreSent(): Unit = runBlocking {
        response = HttpStatusCode.OK to """["Rex","Tom"]"""
        assertEquals(listOf("Rex", "Tom"), api.pets.get(limit = 2))
        request().let {
            assertEquals("GET", it.method)
            assertEquals("/pets?limit=2", it.url)
            assertEquals(null, it.body)
        }

        response = HttpStatusCode.OK to "\"Rex\""
        assertEquals("Rex", api.pets.id("a b").get())
        request().let {
            assertEquals("GET", it.method)
            assertEquals("/pets/a%20b", it.url)
        }
    }
}
