package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.overloaded.union.body.Api
import io.github.nomisrev.render.test.client.overloaded.union.body.Query
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Runtime check for the `client/overloaded-union-body` golden: each overload of a `oneOf` body sends its case, and
 * the overload of the case that is itself a union sends each of the cases of that union.
 */
class OverloadedUnionBodyRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond("", HttpStatusCode.OK)
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun sent(): String {
        val body = assertIs<TextContent>(requests.single().body)
        assertEquals(ContentType.Application.Json, body.contentType.withoutParameters())
        return body.text
    }

    @Test
    fun theCaseThatIsAnObjectIsSent(): Unit = runBlocking {
        api.query.post(Query.Post.SMS(a = "x"))
        assertEquals("""{"a":"x"}""", sent())
    }

    @Test
    fun theFirstCaseOfTheCaseThatIsAUnionIsSent(): Unit = runBlocking {
        api.query.post(Query.Post.MMS.B(b = "x"))
        assertEquals("""{"b":"x"}""", sent())
    }

    @Test
    fun theSecondCaseOfTheCaseThatIsAUnionIsSent(): Unit = runBlocking {
        api.query.post(Query.Post.MMS.C(c = "x"))
        assertEquals("""{"c":"x"}""", sent())
    }
}
