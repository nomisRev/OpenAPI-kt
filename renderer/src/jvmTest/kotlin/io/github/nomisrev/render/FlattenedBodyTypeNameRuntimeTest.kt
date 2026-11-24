package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.flattened.body.type.name.Api
import io.github.nomisrev.render.test.client.flattened.body.type.name.Bucket
import io.github.nomisrev.render.test.client.flattened.body.type.name.Mail
import io.github.nomisrev.render.test.client.flattened.body.type.name.Mappings
import io.github.nomisrev.render.test.client.flattened.body.type.name.Numbered
import io.github.nomisrev.render.test.client.flattened.body.type.name.Pair
import io.github.nomisrev.render.test.client.flattened.body.type.name.Tagged
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Runtime check for the `client/flattened-body-type-name` golden: a type of a flattened body property that is declared
 * under another name is sent under the property's own name, next to the parameter or response whose type kept its
 * name.
 */
class FlattenedBodyTypeNameRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += request
            if (request.url.encodedPath.endsWith("mappings")) {
                respond("""{"id":"m1"}""", HttpStatusCode.Created, headersOf(HttpHeaders.ContentType, "application/json"))
            } else {
                respond("", HttpStatusCode.NoContent)
            }
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun sent(): String {
        val body = assertIs<TextContent>(requests.single().body)
        assertEquals(ContentType.Application.Json, body.contentType.withoutParameters())
        return body.text
    }

    @Test
    fun theParameterAndTheBodyPropertyOfOneNameAreBothSent(): Unit = runBlocking {
        api.bucket.post(delete = Bucket.Post.Delete.True, bodyDelete = Bucket.Post.BodyDelete(quiet = true))
        assertEquals("delete=true", requests.single().url.encodedQuery)
        assertEquals("""{"Delete":{"Quiet":true}}""", sent())
    }

    @Test
    fun theSharedParameterAndTheBodyPropertyOfOneNameAreBothSent(): Unit = runBlocking {
        api.tagged.put(tagging = Tagged.Tagging.True, bodyTagging = Tagged.Put.BodyTagging(key = "k"))
        assertEquals("tagging=true", requests.single().url.encodedQuery)
        assertEquals("""{"Tagging":{"Key":"k"}}""", sent())
    }

    @Test
    fun theBodyPropertyResponseIsSentAndTheResponseIsDecoded(): Unit = runBlocking {
        val delay = Mappings.Post.BodyResponse.Delay.Uniform(lower = 3, type = Mappings.Post.BodyResponse.Delay.Uniform.Type.Uniform)
        val response: Mappings.Post.Response = api.mappings.post(response = Mappings.Post.BodyResponse(delay = delay))
        assertEquals("""{"response":{"delay":{"lower":3,"type":"uniform"}}}""", sent())
        assertEquals(Mappings.Post.Response(id = "m1"), response)
    }

    @Test
    fun theUnionBelowARenamedTypeIsDecodedByItsHelpers() {
        val decoded = Json.decodeFromString(
            Mappings.Post.BodyResponse.serializer(),
            """{"delay":{"median":1.5,"type":"lognormal"}}""",
        )
        assertEquals(
            Mappings.Post.BodyResponse(
                delay = Mappings.Post.BodyResponse.Delay.Lognormal(
                    median = 1.5,
                    type = Mappings.Post.BodyResponse.Delay.Lognormal.Type.Lognormal,
                ),
            ),
            decoded,
        )
    }

    @Test
    fun theBodyPropertyBodyIsSent(): Unit = runBlocking {
        api.mail.post(body = Mail.Post.BodyBody(text = "hi"))
        assertEquals("""{"body":{"text":"hi"}}""", sent())
    }

    @Test
    fun twoTypesOfOneNameAreEachSentUnderTheirProperty(): Unit = runBlocking {
        api.numbered.post(bodyBody = Numbered.Post.BodyBody(a = "x"), body = Numbered.Post.BodyBody2(b = 2))
        assertEquals("""{"bodyBody":{"a":"x"},"body":{"b":2}}""", sent())
        requests.clear()
        api.pair.post(fooBar = Pair.Post.FooBar(a = "x"), foo_bar = Pair.Post.Foo_bar(b = 2))
        assertEquals("""{"foo-bar":{"a":"x"},"foo_bar":{"b":2}}""", sent())
    }
}
