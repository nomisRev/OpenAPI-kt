package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.inline.`enum`.list.default.Api
import io.github.nomisrev.render.test.client.inline.`enum`.list.default.Inclusions
import io.github.nomisrev.render.test.client.inline.`enum`.list.default.Shared
import io.github.nomisrev.render.test.client.inline.`enum`.list.default._2.Events.Get.EventTypes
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
 * Runtime check for the `client/inline-enum-list-default` golden: only required array parameters send their default.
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
    fun onlyTheRequiredListDefaultIsSent(): Unit = runBlocking {
        api.inclusions.get()
        assertEquals("", request().url.encodedQuery)
        api.summaries.imagetags.get()
        assertEquals("", request().url.encodedQuery)
        api.required.get()
        assertEquals("license=commercial", request().url.encodedQuery)
    }

    @Test
    fun explicitEntriesAreSentInOrder(): Unit = runBlocking {
        api._2.events.get(eventTypes = listOf(EventTypes.MessageCreate, EventTypes.ParticipantsLeave))
        assertEquals("event_types=MessageCreate&event_types=ParticipantsLeave", request().url.encodedQuery)
    }

    @Test
    fun bothOperationsOmitTheUnsetSharedParameter(): Unit = runBlocking {
        api.shared.get()
        assertEquals(HttpMethod.Get to "", request().let { it.method to it.url.encodedQuery })
        api.shared.delete()
        assertEquals(HttpMethod.Delete to "", request().let { it.method to it.url.encodedQuery })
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
