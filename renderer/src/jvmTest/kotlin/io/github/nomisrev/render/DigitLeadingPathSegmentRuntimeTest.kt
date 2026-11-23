package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.digit.leading.path.segment.Api
import io.github.nomisrev.render.test.client.digit.leading.path.segment.Plain
import io.github.nomisrev.render.test.client.digit.leading.path.segment._20100401
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/digit-leading-path-segment` golden: the operations below a path segment that starts
 * with a digit are called through the member of the client and take the types their classes declare, and the segment
 * is sent as it is written in the document.
 */
class DigitLeadingPathSegmentRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()
    private val bodies = mutableListOf<String>()

    private val api = Api(
        HttpClient(
            MockEngine { request ->
                requests += request
                bodies += request.body.toByteArray().decodeToString()
                respond("", HttpStatusCode.NoContent)
            }
        ) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.com") }
        }
    )

    private val request: HttpRequestData
        get() = requests.last()

    @Test
    fun aFormFieldOfAnOperationBelowTheSegment() = runBlocking {
        api._20100401.apps.post(method = _20100401.Apps.Post.Body.Method.GET)

        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/2010-04-01/Apps", request.url.encodedPath)
        assertEquals("Method=GET", bodies.last())
    }

    @Test
    fun aBodyWithTwoMediaTypesBelowTheSegment() = runBlocking {
        api._20100401.accounts.post(
            body = _20100401.Accounts.Post.Body(name = "a"),
            requestType = _20100401.Accounts.Post.RequestType.Json,
        )

        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/2010-04-01/Accounts", request.url.encodedPath)
        assertEquals("https://example.com/2010-04-01/Accounts", request.url.toString())
        assertEquals(ContentType.Application.Json, request.body.contentType?.withoutParameters())
        assertEquals("""{"name":"a"}""", bodies.last())
    }

    @Test
    fun aFormFieldOfAnOperationOfANestedPathBelowTheSegment() = runBlocking {
        api._20100401.accounts.sid("AC1").calls.post(status = _20100401.Accounts.SidPath.Calls.Post.Body.Status.Queued)

        assertEquals("/2010-04-01/Accounts/AC1/Calls", request.url.encodedPath)
        assertEquals("Status=queued", bodies.last())
    }

    @Test
    fun aSegmentThatStartsWithADigitBelowAnotherStep() = runBlocking {
        api.plain._2.items.post(kind = Plain.`2`.Items.Post.Body.Kind.B)

        assertEquals("/plain/2/Items", request.url.encodedPath)
        assertEquals("Kind=b", bodies.last())
    }

    @Test
    fun aSegmentThatStartsWithALetter() = runBlocking {
        api.plain.accounts.post(method = Plain.Accounts.Post.Body.Method.POST)

        assertEquals("/plain/Accounts", request.url.encodedPath)
        assertEquals("Method=POST", bodies.last())
    }
}
