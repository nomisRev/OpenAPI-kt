package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.inline.`enum`.list.default.Api
import io.github.nomisrev.render.test.client.inline.`enum`.list.default.Inclusions
import io.github.nomisrev.render.test.client.inline.`enum`.list.default.Shared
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
 * Runtime check for the `client/inline-enum-list-default` golden: the default of an array parameter of an inline enum
 * is the members the document names, and it is sent when the caller passes nothing.
 */
class InlineEnumListDefaultRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond("", HttpStatusCode.NoContent)
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun request(): HttpRequestData = requests.single().also { requests.clear() }

    @Test
    fun theDefaultOfTheOperationIsSent(): Unit = runBlocking {
        api.inclusions.get()
        assertEquals("sort=created_at", request().url.encodedQuery)
        api.summaries.imagetags.get()
        assertEquals("image_status=active", request().url.encodedQuery)
        api.required.get()
        assertEquals("license=commercial", request().url.encodedQuery)
    }

    @Test
    fun aDefaultOfTwoEntriesIsSentInItsOrder(): Unit = runBlocking {
        api._2.events.get()
        assertEquals("event_types=MessageCreate&event_types=ParticipantsLeave", request().url.encodedQuery)
    }

    @Test
    fun theDefaultOfASharedParameterIsSentByEachOperation(): Unit = runBlocking {
        api.shared.get()
        assertEquals(HttpMethod.Get to "sort=created_at", request().let { it.method to it.url.encodedQuery })
        api.shared.delete()
        assertEquals(HttpMethod.Delete to "sort=created_at", request().let { it.method to it.url.encodedQuery })
    }

    @Test
    fun theCallerReplacesOrLeavesOutTheDefault(): Unit = runBlocking {
        api.inclusions.get(sort = listOf(Inclusions.Get.Sort.Id))
        assertEquals("sort=id", request().url.encodedQuery)
        api.inclusions.get(sort = null)
        assertEquals("", request().url.encodedQuery)
        api.shared.get(sort = listOf(Shared.Sort.Id, Shared.Sort.CreatedAt))
        assertEquals("sort=id&sort=created_at", request().url.encodedQuery)
    }
}
