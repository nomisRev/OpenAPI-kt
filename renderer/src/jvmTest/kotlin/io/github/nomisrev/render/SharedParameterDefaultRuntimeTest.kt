package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.shared.parameter.default.Api
import io.github.nomisrev.render.test.client.shared.parameter.default.Differ
import io.github.nomisrev.render.test.client.shared.parameter.default.One
import io.github.nomisrev.render.test.client.shared.parameter.default.P
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/shared-parameter-default` golden: the operations of a path whose parameter differs in
 * its default only share one enum, each sends its own default, and two groups that really differ are each typed with
 * their own enum.
 */
class SharedParameterDefaultRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond("", HttpStatusCode.NoContent)
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun request(): Pair<HttpMethod, String> =
        requests.single()
            .let { it.method to it.url.encodedPath + it.url.encodedQuery.let { query -> if (query.isEmpty()) "" else "?$query" } }
            .also { requests.clear() }

    @Test
    fun eachOperationSendsItsOwnDefault(): Unit = runBlocking {
        api.p.get()
        assertEquals(HttpMethod.Get to "/p?mode=live", request())
        api.p.post()
        assertEquals(HttpMethod.Post to "/p?mode=live", request())
        api.p.put()
        assertEquals(HttpMethod.Put to "/p", request())
        api.p.delete()
        assertEquals(HttpMethod.Delete to "/p", request())
    }

    @Test
    fun theOperationsShareOneEnum(): Unit = runBlocking {
        val draft: P.Mode = P.Mode.Draft
        api.p.get(mode = draft)
        assertEquals(HttpMethod.Get to "/p?mode=draft", request())
        api.p.put(mode = draft)
        assertEquals(HttpMethod.Put to "/p?mode=draft", request())
        api.p.get(mode = null)
        assertEquals(HttpMethod.Get to "/p", request())
        val one: One.Mode = One.Mode.Draft
        api.one.post(mode = one)
        assertEquals(HttpMethod.Post to "/one?mode=draft", request())
        api.one.put(mode = one)
        assertEquals(HttpMethod.Put to "/one?mode=draft", request())
        api.one.get()
        assertEquals(HttpMethod.Get to "/one?mode=live", request())
        api.one.put()
        assertEquals(HttpMethod.Put to "/one", request())
    }

    @Test
    fun theOperationsOfTheClientShareOneEnum(): Unit = runBlocking {
        api.get()
        assertEquals(HttpMethod.Get to "?mode=live", request())
        api.put()
        assertEquals(HttpMethod.Put to "", request())
        api.put(mode = Api.Mode.Draft)
        assertEquals(HttpMethod.Put to "?mode=draft", request())
        api.post(mode = Api.Mode.Draft)
        assertEquals(HttpMethod.Post to "?mode=draft", request())
    }

    @Test
    fun groupsThatDifferAreEachTypedWithTheirOwnEnum(): Unit = runBlocking {
        // The first group in the order of the methods keeps the class of the path.
        api.differ.delete(mode = Differ.Mode.C)
        assertEquals(HttpMethod.Delete to "/differ?mode=c", request())
        api.differ.put(mode = Differ.Mode.D)
        assertEquals(HttpMethod.Put to "/differ?mode=d", request())
        // The later group is declared by each of its operations.
        api.differ.get(mode = Differ.Get.Mode.A)
        assertEquals(HttpMethod.Get to "/differ?mode=a", request())
        api.differ.post(mode = Differ.Post.Mode.B)
        assertEquals(HttpMethod.Post to "/differ?mode=b", request())
    }
}
