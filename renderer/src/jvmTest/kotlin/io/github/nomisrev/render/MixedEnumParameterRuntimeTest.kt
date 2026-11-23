package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.mixed.`enum`.parameter.Api
import io.github.nomisrev.render.test.client.mixed.`enum`.parameter.Forms
import io.github.nomisrev.render.test.client.mixed.`enum`.parameter.Sms
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.serialization.kotlinx.json.json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking

/**
 * Runtime check for the `mixed-enum-parameter` golden: an enum without a `type` and with members of different JSON
 * types is an enum of its JSON values, sent as the content of the value of the member wherever a parameter or form
 * field is serialized, as the `delivered` query parameter of the nexmo.com conversion API (`[true, false, 0, 1]`) is.
 * The path parameter (`["fast", 1]`) is one class per member.
 */
class MixedEnumParameterRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api = Api(
        HttpClient(
            MockEngine { request ->
                requests += request
                respond("", HttpStatusCode.NoContent)
            }
        ) {
            defaultRequest { url("https://example.com") }
            install(ContentNegotiation) { json() }
        }
    )

    private val request: HttpRequestData
        get() = requests.last()

    @Test
    fun aQueryParameterIsTheTextOfTheMember(): Unit = runBlocking {
        api.sms.fast.post(delivered = Sms.Mode.Post.Delivered.True)
        assertEquals("delivered=true", request.url.encodedQuery)

        api.sms.fast.post(delivered = Sms.Mode.Post.Delivered.`0`)
        assertEquals("delivered=0", request.url.encodedQuery)
    }

    @Test
    fun aPathHeaderAndCookieParameterAreTheTextOfTheMember(): Unit = runBlocking {
        api.sms._1.post(
            delivered = Sms.Mode.Post.Delivered.False,
            xDelivered = Sms.Mode.Post.XDelivered.True,
            deliveredCookie = Sms.Mode.Post.DeliveredCookie.`0`,
        )

        assertEquals("/sms/1", request.url.encodedPath)
        assertEquals("delivered=false", request.url.encodedQuery)
        assertEquals("true", request.headers["X-Delivered"])
        assertEquals("delivered-cookie=0", request.headers[HttpHeaders.Cookie])
    }

    @Test
    fun aStringMemberIsSentWithoutJsonQuotes(): Unit = runBlocking {
        api.sms.fast.post(delivered = Sms.Mode.Post.Delivered.`1`)

        assertEquals("/sms/fast", request.url.encodedPath)
    }

    @Test
    fun aFormFieldIsTheTextOfTheMember(): Unit = runBlocking {
        api.forms.post(flag = Forms.Post.Body.Flag.False, label = Forms.Post.Body.Label.A)
        assertEquals("flag=false&label=a", request.formBody())

        api.forms.post(flag = Forms.Post.Body.Flag.`1`, label = Forms.Post.Body.Label.`1`)
        assertEquals("flag=1&label=1", request.formBody())
    }

    private fun HttpRequestData.formBody(): String =
        requireNotNull((body as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString())
}
