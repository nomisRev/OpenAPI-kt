package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.nulltype.Api
import io.github.nomisrev.render.test.client.nulltype.Holder
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Runtime check for the `client/nulltype` golden, with the default `Json`: a property of the null type decodes
 * `null` and nothing else and encodes `null`; an optional one is absent or `null`; the query parameter of the null
 * type is not sent.
 */
class NullTypeRuntimeTest {
    private val json = Json

    @Test
    fun aRequiredNullPropertyDecodesAndEncodesNull() {
        val holder = json.decodeFromString<Holder>("""{ "always": null, "id": "x" }""")
        assertEquals(Holder(always = JsonNull, id = "x"), holder)
        assertEquals(
            json.parseToJsonElement("""{ "always": null, "id": "x" }"""),
            json.parseToJsonElement(json.encodeToString(holder)),
        )
    }

    @Test
    fun anOptionalNullPropertyIsAbsentOrNull() {
        assertEquals(
            Holder(always = JsonNull),
            json.decodeFromString<Holder>("""{ "always": null, "maybe": null, "viaRef": null, "spelled": null }"""),
        )
        assertEquals(
            json.parseToJsonElement("""{ "always": null, "maybe": null, "viaRef": null, "spelled": null }"""),
            json.parseToJsonElement(
                json.encodeToString(Holder(always = JsonNull, maybe = JsonNull, viaRef = JsonNull, spelled = JsonNull))
            ),
        )
    }

    @Test
    fun aListOfTheNullTypeIsAListOfNulls() {
        val holder = json.decodeFromString<Holder>("""{ "always": null, "list": [null, null] }""")
        assertEquals(Holder(always = JsonNull, list = listOf(JsonNull, JsonNull)), holder)
        assertFailsWith<SerializationException> {
            json.decodeFromString<Holder>("""{ "always": null, "list": [1] }""")
        }
    }

    @Test
    fun anyOtherValueDoesNotDecode() {
        for (document in listOf(
            """{ "always": "x" }""",
            """{ "always": 1 }""",
            """{ "always": {} }""",
            """{ }""",
            """{ "always": null, "maybe": "x" }""",
            """{ "always": null, "viaRef": false }""",
            """{ "always": null, "spelled": [] }""",
        )) {
            assertFailsWith<SerializationException>(document) { json.decodeFromString<Holder>(document) }
        }
    }

    @Test
    fun theNullTypeQueryParameterIsNotSent(): Unit = runBlocking {
        val urls = mutableListOf<String>()
        val sent = mutableListOf<String>()
        val api = Api(HttpClient(MockEngine { request ->
            urls += request.url.toString()
            (request.body as? OutgoingContent.ByteArrayContent)?.let { sent += it.bytes().decodeToString() }
            respond("""{ "always": null }""", headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })
        assertEquals(Holder(always = JsonNull), api.holders.post(Holder(always = JsonNull), limit = 3))
        assertEquals(listOf("http://localhost/holders?limit=3"), urls)
        assertEquals(json.parseToJsonElement("""{ "always": null }"""), json.parseToJsonElement(sent.single()))
    }
}
