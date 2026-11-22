package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.freeformobject.union.branch.Anything
import io.github.nomisrev.render.test.client.freeformobject.union.branch.Api
import io.github.nomisrev.render.test.client.freeformobject.union.branch.B
import io.github.nomisrev.render.test.client.freeformobject.union.branch.Owner
import io.github.nomisrev.render.test.client.freeformobject.union.branch.User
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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Runtime check for the `client/freeformobject-union-branch` golden, with the default `Json`: a free-form object
 * branch decodes any object (after the typed object cases) and no other kind of value, while a branch without `type`
 * still decodes any value.
 */
class FreeFormObjectUnionBranchRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun anObjectIsTheObjectCaseAndRoundTrips() = runBlocking {
        val json = """{"a":1,"b":[true],"c":{"d":"e"}}"""
        val expected = B.CaseJsonObject(
            JsonObject(
                mapOf(
                    "a" to JsonPrimitive(1),
                    "b" to JsonArray(listOf(JsonPrimitive(true))),
                    "c" to JsonObject(mapOf("d" to JsonPrimitive("e"))),
                )
            )
        )
        assertEquals(expected, Json.decodeFromString<B>(json))
        assertEquals(json, Json.encodeToString<B>(expected))
        assertEquals(expected, api(json).deployment.get())
        assertEquals(B.CaseJsonObject(JsonObject(emptyMap())), Json.decodeFromString<B>("{}"))
    }

    @Test
    fun aUserIsTheUserCaseAndAnyOtherObjectTheObjectCase(): Unit = runBlocking {
        assertEquals(Owner.CaseUser(User(id = 1, name = "n")), api("""{"id":1,"name":"n"}""").account.get())
        // Without `id` this is no `User`; it is still an object.
        val notAUser = """{"name":"x"}"""
        assertEquals(Owner.CaseJsonObject(JsonObject(mapOf("name" to JsonPrimitive("x")))), api(notAUser).account.get())
        assertEquals(notAUser, Json.encodeToString(Json.decodeFromString<Owner>(notAUser)))
        // `User` does not admit a wrong `id`: any object, which is taken when no other case admits the value.
        assertEquals(Owner.CaseJsonObject(JsonObject(mapOf("id" to JsonPrimitive("x")))), api("""{"id":"x"}""").account.get())
    }

    @Test
    fun aStringIsTheStringCase() = runBlocking {
        assertEquals(B.CaseString("x"), Json.decodeFromString<B>("\"x\""))
        assertEquals(B.CaseString("x"), api("\"x\"").deployment.get())
    }

    @Test
    fun aNumberOrAnArrayIsNoCaseOfAnObjectOrAString() {
        assertFailsWith<SerializationException> { Json.decodeFromString<B>("42") }
        assertFailsWith<SerializationException> { Json.decodeFromString<B>("true") }
        assertFailsWith<SerializationException> { Json.decodeFromString<B>("[1,2]") }
        assertFailsWith<JsonConvertException> { runBlocking { api("42").deployment.get() } }
        assertFailsWith<SerializationException> { Json.decodeFromString<Owner>("42") }
        assertFailsWith<SerializationException> { Json.decodeFromString<Owner>("[1]") }
    }

    @Test
    fun aBranchWithoutATypeStillDecodesAnyValue() {
        assertEquals("42", Json.encodeToString(Json.decodeFromString<Anything>("42")))
        assertEquals("[1,2]", Json.encodeToString(Json.decodeFromString<Anything>("[1,2]")))
        assertEquals(Anything.CaseString("x"), Json.decodeFromString<Anything>("\"x\""))
    }
}
