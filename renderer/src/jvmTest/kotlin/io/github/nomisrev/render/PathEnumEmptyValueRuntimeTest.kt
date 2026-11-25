package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.path.`enum`.empty.`value`.Api
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/path-enum-empty-value` golden: the step of the member `""` of an enum path parameter
 * requests the path with the empty segment, and the other members request theirs.
 */
class PathEnumEmptyValueRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond("", HttpStatusCode.NoContent)
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun path(): String = requests.single().url.encodedPath.also { requests.clear() }

    @Test
    fun theEmptyMemberRequestsTheEmptySegment(): Unit = runBlocking {
        api.c.empty.get()
        assertEquals("/c/", path())
        api.c.b.get()
        assertEquals("/c/B", path())
        api.c.p.get()
        assertEquals("/c/P", path())
    }

    @Test
    fun aSegmentBelowTheEmptyMemberFollowsTheEmptySegment(): Unit = runBlocking {
        api.order.empty.search("x").get()
        assertEquals("/order//x", path())
        api.order.b.search("x").get()
        assertEquals("/order/B/x", path())
    }

    @Test
    fun theMemberNamedEmptyKeepsItsNameAndTheEmptyMemberIsNumbered(): Unit = runBlocking {
        api.d.empty.get()
        assertEquals("/d/empty", path())
        api.d.empty2.get()
        assertEquals("/d/", path())
        // The same whichever member the document writes first.
        api.e.empty.get()
        assertEquals("/e/empty", path())
        api.e.empty2.get()
        assertEquals("/e/", path())
    }
}
