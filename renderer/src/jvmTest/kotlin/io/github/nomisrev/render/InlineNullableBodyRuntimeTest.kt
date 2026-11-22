package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.`inline`.nullable.body.AnyOf
import io.github.nomisrev.render.test.client.`inline`.nullable.body.Api
import io.github.nomisrev.render.test.client.`inline`.nullable.body.OneOf
import io.github.nomisrev.render.test.client.`inline`.nullable.body.SeveralMediaTypes
import io.github.nomisrev.render.test.client.`inline`.nullable.body.User
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.JsonConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/**
 * Runtime check for the `client/inline-nullable-body` golden, with the default `Json`: an inline response body that
 * admits `null` returns a JSON `null` as Kotlin `null`, and still decodes a value.
 */
class InlineNullableBodyRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun aNullableInlineObjectIsNullOrTheObject(): Unit = runBlocking {
        assertNull(api("null").`object`.get())
        assertEquals("x", api("""{"id":"x"}""").`object`.get()?.id)
    }

    @Test
    fun aNullableInlineOneOfIsNullOrACase(): Unit = runBlocking {
        assertNull(api("null").oneOf.get())
        assertEquals(OneOf.Get.Response.CaseUser(User(id = 1)), api("""{"id":1}""").oneOf.get())
        assertEquals(OneOf.Get.Response.CaseString("x"), api("\"x\"").oneOf.get())
    }

    @Test
    fun anAnyOfWithANullableMemberIsNullOrACase(): Unit = runBlocking {
        assertNull(api("null").anyOf.get())
        assertEquals(AnyOf.Get.Response.CaseUser(User(id = 1)), api("""{"id":1}""").anyOf.get())
        assertEquals(
            AnyOf.Get.Response.CaseJsonObject(JsonObject(mapOf("other" to JsonPrimitive("x")))),
            api("""{"other":"x"}""").anyOf.get(),
        )
        // `User` does not admit a wrong `id`: any object, which is taken when no other case admits the value.
        assertEquals(
            AnyOf.Get.Response.CaseJsonObject(JsonObject(mapOf("id" to JsonPrimitive("x")))),
            api("""{"id":"x"}""").anyOf.get(),
        )
    }

    @Test
    fun aNullableInlineBodyOfOneMediaTypeOfSeveralIsNullOrTheValue(): Unit = runBlocking {
        assertNull(api("null").severalMediaTypes.get.json())
        assertEquals("x", api("""{"id":"x"}""").severalMediaTypes.get.json()?.id)
        assertNull(api("null").severalMediaTypes.get.vndApiJson())
        assertEquals(
            SeveralMediaTypes.Get.VndApiJsonResponse.CaseString("x"),
            api("\"x\"").severalMediaTypes.get.vndApiJson(),
        )
    }
}
