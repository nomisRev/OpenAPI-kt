package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.list.default.Api
import io.github.nomisrev.render.test.client.list.default.Nullable
import io.github.nomisrev.render.test.client.list.default.Plan
import io.github.nomisrev.render.test.client.list.default.Scalar
import io.github.nomisrev.render.test.client.list.default.Schedule
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Runtime check for the `client/list-default` golden: what is sent for a list default when the caller passes nothing.
 */
class ListDefaultRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond("", HttpStatusCode.NoContent)
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun query(): String = requests.single().url.encodedQuery.also { requests.clear() }

    @Test
    fun anUnsetArrayWithAScalarDefaultIsOmitted(): Unit = runBlocking {
        api.scalar.get()
        assertEquals("", query())
        api.scalar.get(sort = listOf(Scalar.Get.Sort.Id, Scalar.Get.Sort.CreatedAt), tags = null)
        assertEquals("sort=id&sort=created_at", query())
    }

    @Test
    fun explicitListsUseTheSameValuesAsTheModelDefaults(): Unit = runBlocking {
        val plan = Plan(pets = emptyList(), points = emptyList(), leap = emptyList(), single = emptyList())
        api.items.get(days = plan.days, moments = plan.moments, ids = plan.ids, states = plan.states)
        assertEquals(
            "days=2020-01-31&moments=2020-01-31T10%3A00%3A00Z&ids=123e4567-e89b-12d3-a456-426614174000&states=off",
            query(),
        )
        api.items.post(plan)
        assertEquals(
            """{"days":["2020-01-31"],"moments":["2020-01-31T10:00:00Z"],"ids":["123e4567-e89b-12d3-a456-426614174000"],""" +
                """"states":["off"],"none":[],"pets":[],"points":[],"leap":[],"single":[]}""",
            assertIs<TextContent>(requests.single().body).text,
        )
    }

    @Test
    fun aNullEntryOfADefaultIsAnEntryOfNullableItems(): Unit = runBlocking {
        val schedule = Schedule()
        assertEquals(listOf(null, Schedule.Active.Start), schedule.active)
        api.nullable.post(schedule)
        assertEquals("""{"active":[null,"start"]}""", assertIs<TextContent>(requests.single().body).text)
        requests.clear()
        api.nullable.post(Schedule(active = listOf(Schedule.Active.Stop)))
        assertEquals("""{"active":["stop"]}""", assertIs<TextContent>(requests.single().body).text)
    }

    @Test
    fun nullEntriesInExplicitQueryListsAreOmitted(): Unit = runBlocking {
        // A null item has no serialization in a query (the warning of the parameter): the other entries are sent.
        api.nullable.get(active = listOf(null, Nullable.Get.Active.Start), labels = listOf(null, "a"))
        assertEquals("active=start&labels=a", query())
        api.nullable.get(active = listOf(Nullable.Get.Active.Stop, null), strict = listOf(Nullable.Get.Strict.Start), labels = null)
        assertEquals("active=stop&strict=start", query())
    }

    @Test
    fun aDefaultWithAnEntryThatCannotBeReadIsNotSent(): Unit = runBlocking {
        api.unreadable.get()
        assertEquals("", query())
        api.unreadable.get(ids = listOf(3), flags = listOf(false), names = listOf("b"), ok = null)
        assertEquals("ids=3&flags=false&names=b", query())
    }
}
