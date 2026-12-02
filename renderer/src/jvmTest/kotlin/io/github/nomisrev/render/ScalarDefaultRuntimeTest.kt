package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.scalar.default.Api
import io.github.nomisrev.render.test.client.scalar.default.CountChoice
import io.github.nomisrev.render.test.client.scalar.default.SettingsModel
import io.github.nomisrev.render.test.client.scalar.default.Event
import io.github.nomisrev.render.test.client.scalar.default.Optional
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
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Runtime check for the `client/scalar-default` golden: what is sent for the default of a date, a date-time and a
 * UUID when the caller passes nothing, and that the class with such a default is read and written by its serializer.
 */
@OptIn(ExperimentalUuidApi::class)
class ScalarDefaultRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun api(response: String = "", status: HttpStatusCode = HttpStatusCode.NoContent) =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond(response, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        }) {
            install(ContentNegotiation) { json() }
        })

    private val uuid = "123e4567-e89b-12d3-a456-426614174000"

    @Test
    fun unionDefaultsUseTheirDeclaredJsonKinds() {
        val settings = SettingsModel()
        assertEquals(SettingsModel.Value.CaseString("x"), settings.value)
        assertEquals(Long.MIN_VALUE, settings.minimum)
        assertEquals(CountChoice.CaseLong(Long.MIN_VALUE), settings.count)
        assertEquals(SettingsModel.Quoted.CaseString("1"), settings.quoted)
        val wire = """{"value":"x","count":-9223372036854775808,"minimum":-9223372036854775808,"quoted":"1"}"""
        assertEquals(wire, Json.encodeToString(SettingsModel.serializer(), settings))
        assertEquals(settings, Json.decodeFromString(SettingsModel.serializer(), wire))
    }

    @Test
    fun explicitQueryValuesAndTheDefaultHeaderAreSent(): Unit = runBlocking {
        api().events.get(day = LocalDate(2020, 1, 31), at = Instant.parse("2020-01-31T10:00:00Z"), id = Uuid.parse(uuid))
        // `leap`, a day that does not exist, has no default.
        assertEquals("day=2020-01-31&at=2020-01-31T10%3A00%3A00Z&id=$uuid", requests.single().url.encodedQuery)
        assertEquals(uuid, requests.single().headers["trace"])
        requests.clear()

        api().events.get(day = LocalDate(2024, 2, 29), at = null, id = null, leap = LocalDate(2024, 3, 1), trace = null)
        assertEquals("day=2024-02-29&leap=2024-03-01", requests.single().url.encodedQuery)
        assertNull(requests.single().headers["trace"])
    }

    @Test
    fun aRequiredDateHasItsDefaultAndTheClassRoundTrips(): Unit = runBlocking {
        val event = Event()
        assertEquals(LocalDate(2020, 1, 31), event.start)
        // An optional property is absent until the caller sets it, as an optional string with a default is.
        assertNull(event.day)
        assertEquals(Optional.Absent, event.end)
        api().events.post(event)
        assertEquals("""{"start":"2020-01-31"}""", assertIs<TextContent>(requests.single().body).text)

        val json = """{"day":"2024-02-29","at":"2024-02-29T10:00:00Z","id":"$uuid","start":"2024-03-01","end":null,""" +
            """"leap":"2024-02-29","origin":{"x":1},"labels":{"a":1},"meta":{}}"""
        val read = api(json, HttpStatusCode.OK).events.last.get()
        assertEquals(LocalDate(2024, 2, 29), read.day)
        assertEquals(Instant.parse("2024-02-29T10:00:00Z"), read.at)
        assertEquals(Uuid.parse(uuid), read.id)
        assertEquals(LocalDate(2024, 3, 1), read.start)
        assertEquals(Optional.Null, read.end)
        assertEquals(Event.Origin(x = 1), read.origin)
        assertEquals(json, Json.encodeToString(read))
        // The default is the value of the argument the caller leaves out.
        assertEquals(event, Event(start = LocalDate(2020, 1, 31)))
    }
}
