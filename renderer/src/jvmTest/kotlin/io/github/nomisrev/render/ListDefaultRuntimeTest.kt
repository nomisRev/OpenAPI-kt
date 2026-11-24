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
    fun aScalarDefaultIsSentAsTheListOfThatOneEntry(): Unit = runBlocking {
        api.scalar.get()
        assertEquals("sort=created_at&tags=new", query())
        api.scalar.get(sort = listOf(Scalar.Get.Sort.Id, Scalar.Get.Sort.CreatedAt), tags = null)
        assertEquals("sort=id&sort=created_at", query())
    }

    @Test
    fun aDefaultOfDatesDateTimesUuidsAndAReferencedEnumIsSent(): Unit = runBlocking {
        api.items.get()
        // `leap`, a day that does not exist, has no default.
        assertEquals(
            "days=2020-01-31&moments=2020-01-31T10%3A00%3A00Z&ids=123e4567-e89b-12d3-a456-426614174000&states=off",
            query(),
        )
        // The defaults that can be read are those of the properties; the others are arguments the caller gives.
        val plan = Plan(pets = emptyList(), points = emptyList(), leap = emptyList(), single = emptyList())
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
    fun aNullEntryOfADefaultInAQueryIsLeftOutAsAnyNullItemIs(): Unit = runBlocking {
        // A null item has no serialization in a query (the warning of the parameter): the other entries are sent.
        api.nullable.get()
        assertEquals("active=start&labels=a", query())
        api.nullable.get(active = listOf(Nullable.Get.Active.Stop, null), strict = listOf(Nullable.Get.Strict.Start), labels = null)
        assertEquals("active=stop&strict=start", query())
    }

    @Test
    fun aDefaultWithAnEntryThatCannotBeReadIsNotSent(): Unit = runBlocking {
        // Not `ids=1`, `flags=true` or `names=a` either: only the default that is read whole is sent.
        api.unreadable.get()
        assertEquals("ok=1&ok=2", query())
        api.unreadable.get(ids = listOf(3), flags = listOf(false), names = listOf("b"), ok = null)
        assertEquals("ids=3&flags=false&names=b", query())
    }
}
