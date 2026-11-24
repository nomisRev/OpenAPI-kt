package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.parameter.name.without.identifier.Api
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/parameter-name-without-identifier` golden: an argument that is named after its
 * location is sent under the name the document gives, the empty name too, and a path parameter whose name is
 * sanitised or numbered is sent where its template expression stands.
 */
class ParameterNameWithoutIdentifierRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond("", HttpStatusCode.NoContent)
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun request(): HttpRequestData = requests.single().also { requests.clear() }

    private fun HttpRequestData.pathAndQuery(): String =
        url.encodedPath + url.encodedQuery.let { if (it.isEmpty()) "" else "?$it" }

    @Test
    fun theEmptyNameIsSentAsItIsDeclared(): Unit = runBlocking {
        api.customers.get(query0 = "a")
        assertEquals("/customers?=a", request().pathAndQuery())
        api.customers.get()
        assertEquals("/customers", request().pathAndQuery())
    }

    @Test
    fun aNameOfSymbolsIsSentAsItIsDeclared(): Unit = runBlocking {
        api.content.get(query0 = "a/b")
        assertEquals("/content?...=a%2Fb", request().pathAndQuery())
        api.taken.get(query0 = "real", query1 = "dots")
        assertEquals("/taken?query0=real&...=dots", request().pathAndQuery())
    }

    @Test
    fun eachLocationCountsItsOwnParameters(): Unit = runBlocking {
        api.many.get(query0 = "a", query1 = "b", query2 = "c", header0 = "h", cookie0 = "k")
        val request = request()
        assertEquals("/many?=a&...=b&_=c", request.pathAndQuery())
        assertEquals("h", request.headers["--"])
        assertEquals("__=k", request.headers[HttpHeaders.Cookie])
    }

    @Test
    fun aPathParameterIsSentWhereItsExpressionStands(): Unit = runBlocking {
        api.insights.insightId("i 1").get()
        assertEquals("/insights/i%201", request().pathAndQuery())
        api.insights.insightId("i1").query.get()
        assertEquals("/insights/i1/query", request().pathAndQuery())
        api.files.path0("f").get()
        assertEquals("/files/f", request().pathAndQuery())
        api.pairs.path0("a").path1("b").get()
        assertEquals("/pairs/a/b", request().pathAndQuery())
    }
}
