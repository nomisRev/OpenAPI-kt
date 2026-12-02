package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.wide.operation.Api
import io.github.nomisrev.render.test.client.wide.operation.Search
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class WideOperationRuntimeTest {
    @Test
    fun builderOmitsUnsetQueryDefaultsAndEncodesExplicitValues() = runBlocking {
        var requests = 0
        Api(HttpClient(MockEngine { request ->
            requests++
            assertEquals(if (requests == 1) setOf("address__city") else setOf("address__city", "limit"), request.url.parameters.names())
            assertEquals("New York & Co", request.url.parameters["address__city"])
            assertEquals(if (requests == 1) null else "10", request.url.parameters["limit"])
            assertEquals("42", request.headers["batch"])
            respond("", HttpStatusCode.NoContent)
        })).use { api ->
            val missing = assertFailsWith<IllegalStateException> { api.search.get {} }
            assertTrue("batch" in missing.message.orEmpty())
            api.search.get {
                batch = 42
                addressCity = "New York & Co"
            }
            api.search.get {
                batch = 42
                addressCity = "New York & Co"
                limit = 10
            }
        }
        assertEquals(2, requests)
    }

    @Test
    fun overloadedBuildersDistinguishAbsentBodyAndRequiredNullableField() = runBlocking {
        var requests = 0
        Api(HttpClient(MockEngine { request ->
            assertEquals("abc", request.url.parameters["token"])
            if (requests++ == 0) assertIs<OutgoingContent.NoContent>(request.body)
            else assertEquals("""{"label":null}""", request.body.toByteArray().decodeToString())
            respond("", HttpStatusCode.NoContent)
        }) { install(ContentNegotiation) { json() } }).use { api ->
            api.search.post(Search.Post.Request().apply { token = "abc" })
            val body = Search.Post.Request2().apply { token = "abc" }
            val missing = assertFailsWith<IllegalStateException> { api.search.post(body) }
            assertTrue("label" in missing.message.orEmpty())
            body.label = null
            api.search.post(body)
        }
        assertEquals(2, requests)
    }
}
