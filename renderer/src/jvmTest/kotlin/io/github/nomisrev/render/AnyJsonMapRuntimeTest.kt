package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.any.json.map.Api
import io.github.nomisrev.render.test.client.any.json.map.Extended
import io.github.nomisrev.render.test.client.any.json.map.Holder
import io.github.nomisrev.render.test.client.any.json.map.Mixed
import io.github.nomisrev.render.test.client.any.json.map.Optional
import io.github.nomisrev.render.test.client.any.json.map.Payload
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.JsonConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Runtime check for the `client/any-json-map` golden, with the default `Json`: an object whose values are any JSON is
 * a `JsonObject`, decodes any object and no other kind of value, and encodes to the bytes it was decoded from.
 */
class AnyJsonMapRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private val nested = JsonObject(
        mapOf(
            "a" to JsonPrimitive(1),
            "b" to JsonArray(listOf(JsonPrimitive(true), JsonNull)),
            "c" to JsonObject(mapOf("d" to JsonPrimitive("e"))),
        )
    )

    @Test
    fun anObjectOfAnyJsonHasTheTypeJsonObject() {
        val holder = Holder(anything = nested, items = listOf(nested))
        val anything: JsonObject = holder.anything
        val maybe: Optional<JsonObject> = holder.maybe
        val nullables: JsonObject? = holder.nullables
        val items: List<JsonObject>? = holder.items
        val labels: Map<String, String>? = holder.labels
        val additional: JsonObject? = Extended(name = "n", additional = nested).additional
        val payload: JsonObject = Payload.CaseJsonElementsMap(nested).value
        assertEquals(
            listOf(nested, Optional.Absent, null, listOf(nested), null, nested, nested),
            listOf(anything, maybe, nullables, items, labels, additional, payload),
        )
    }

    @Test
    fun anObjectOfAnyJsonIsAJsonObjectAndRoundTrips(): Unit = runBlocking {
        val json = """{"anything":{"a":1,"b":[true,null],"c":{"d":"e"}},"labels":{"k":"v"},"maybe":{"x":null},""" +
            """"nullables":{"n":null,"m":2},"items":[{"a":1,"b":[true,null],"c":{"d":"e"}},{}]}"""
        val expected = Holder(
            anything = nested,
            labels = mapOf("k" to "v"),
            maybe = Optional.Value(JsonObject(mapOf("x" to JsonNull))),
            nullables = JsonObject(mapOf("n" to JsonNull, "m" to JsonPrimitive(2))),
            items = listOf(nested, JsonObject(emptyMap())),
        )
        assertEquals(expected, Json.decodeFromString<Holder>(json))
        assertEquals(json, Json.encodeToString(expected))
        assertEquals(expected, api(json).holders.get())
    }

    @Test
    fun aNullOrAbsentObjectOfAnyJsonRoundTrips() {
        val absent = """{"anything":{}}"""
        assertEquals(Holder(anything = JsonObject(emptyMap())), Json.decodeFromString<Holder>(absent))
        assertEquals(absent, Json.encodeToString(Json.decodeFromString<Holder>(absent)))
        val explicitNull = """{"anything":{},"maybe":null}"""
        assertEquals(Optional.Null, Json.decodeFromString<Holder>(explicitNull).maybe)
        assertEquals(explicitNull, Json.encodeToString(Json.decodeFromString<Holder>(explicitNull)))
    }

    @Test
    fun aValueThatIsNoObjectIsNoObjectOfAnyJson() {
        assertFailsWith<SerializationException> { Json.decodeFromString<Holder>("""{"anything":1}""") }
        assertFailsWith<SerializationException> { Json.decodeFromString<Holder>("""{"anything":[1]}""") }
        assertFailsWith<SerializationException> { Json.decodeFromString<Holder>("""{"anything":"x"}""") }
        assertFailsWith<SerializationException> { Json.decodeFromString<Holder>("""{"anything":{},"items":[1]}""") }
        assertFailsWith<JsonConvertException> { runBlocking { api("""{"anything":true}""").holders.get() } }
    }

    @Test
    fun bothOpenObjectSpellingsRequireObjects() {
        for (field in listOf("maybe", "nullables")) {
            for (invalid in listOf("42", "[]")) {
                assertFailsWith<SerializationException> {
                    Json.decodeFromString<Holder>("""{"anything":{},"$field":$invalid}""")
                }
            }
        }
    }

    @Test
    fun theAdditionalPropertiesOfAnyJsonAreAJsonObjectAndRoundTrip(): Unit = runBlocking {
        val json = """{"name":"n","a":1,"b":[true,null],"c":{"d":"e"}}"""
        val expected = Extended(name = "n", additional = nested)
        assertEquals(expected, Json.decodeFromString<Extended>(json))
        assertEquals(json, Json.encodeToString(expected))
        assertEquals(expected, api(json).extensions.get())
        assertEquals(Extended(name = "n"), Json.decodeFromString<Extended>("""{"name":"n"}"""))
        assertEquals("""{"name":"n","z":null}""", Json.encodeToString(Json.decodeFromString<Extended>("""{"name":"n","z":null}""")))
    }

    @Test
    fun aUnionBranchOfAnyJsonIsAJsonObjectCase(): Unit = runBlocking {
        val json = """{"a":1,"b":[true,null],"c":{"d":"e"}}"""
        assertEquals(Payload.CaseJsonElementsMap(nested), Json.decodeFromString<Payload>(json))
        assertEquals(json, Json.encodeToString<Payload>(Payload.CaseJsonElementsMap(nested)))
        assertEquals(Payload.CaseJsonElementsMap(nested), api(json).payloads.get())
        assertEquals(Payload.CaseString("x"), Json.decodeFromString<Payload>("\"x\""))
        assertFailsWith<SerializationException> { Json.decodeFromString<Payload>("1") }
        assertFailsWith<SerializationException> { Json.decodeFromString<Payload>("[1]") }
    }

    @Test
    fun aMapOfAnyJsonAndAFreeFormObjectBranchAreOneCase(): Unit = runBlocking {
        val json = """{"a":1,"b":[true,null],"c":{"d":"e"}}"""
        assertEquals(Mixed.CaseJsonElementsMap(nested), Json.decodeFromString<Mixed>(json))
        assertEquals(json, Json.encodeToString<Mixed>(Mixed.CaseJsonElementsMap(nested)))
        assertEquals(Mixed.CaseJsonElementsMap(nested), api(json).mixtures.get())
        assertEquals(Mixed.CaseLong(3), Json.decodeFromString<Mixed>("3"))
        // Exhaustive with these two cases only: the free-form object branch is no case of its own.
        val name = when (Json.decodeFromString<Mixed>(json)) {
            is Mixed.CaseJsonElementsMap -> "object"
            is Mixed.CaseLong -> "integer"
        }
        assertEquals("object", name)
        assertFailsWith<SerializationException> { Json.decodeFromString<Mixed>("\"x\"") }
    }
}
