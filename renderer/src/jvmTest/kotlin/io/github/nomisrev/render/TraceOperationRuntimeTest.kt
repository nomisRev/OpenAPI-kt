package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.trace.operation.Api
import io.github.nomisrev.render.test.client.trace.operation.Echo
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/trace-operation` golden: a `trace` operation is sent with the method `TRACE`, with
 * its parameters where the spec puts them, and its response is decoded; the `get` next to it is still a `GET`.
 */
class TraceOperationRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api = Api(
        HttpClient(
            MockEngine { request ->
                requests += request
                respond(
                    """{"message":"traced"}""",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            }
        ) {
            defaultRequest { url("https://example.com") }
            install(ContentNegotiation) { json() }
        }
    )

    private val request: HttpRequestData
        get() = requests.single()

    @Test
    fun aTraceOperationWithoutParametersIsSentAsTrace(): Unit = runBlocking {
        api.anything.trace()

        assertEquals(HttpMethod.Trace, request.method)
        assertEquals("TRACE", request.method.value)
        assertEquals("https://example.com/anything", request.url.toString())
    }

    @Test
    fun aTraceOperationSendsItsParametersAndDecodesItsResponse(): Unit = runBlocking {
        val echo = api.echoes.id("a b").trace(limit = 5, method = "GET", xTraceId = "t-1")

        assertEquals(Echo(message = "traced"), echo)
        assertEquals("TRACE", request.method.value)
        assertEquals("https://example.com/echoes/a%20b?limit=5&method=GET", request.url.toString())
        assertEquals("5", request.url.parameters["limit"])
        assertEquals("t-1", request.headers["X-Trace-Id"])
    }

    @Test
    fun theGetNextToATraceIsStillAGet(): Unit = runBlocking {
        api.anything.get()

        assertEquals(HttpMethod.Get, request.method)
        assertEquals("https://example.com/anything", request.url.toString())
    }
}
