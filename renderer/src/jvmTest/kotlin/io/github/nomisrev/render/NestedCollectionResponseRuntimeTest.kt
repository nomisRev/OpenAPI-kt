package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.nested.collection.response.Api
import io.github.nomisrev.render.test.client.nested.collection.response.Arrays
import io.github.nomisrev.render.test.client.nested.collection.response.Enums
import io.github.nomisrev.render.test.client.nested.collection.response.Maps
import io.github.nomisrev.render.test.client.nested.collection.response.Sealed
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Runtime check for the `client/nested-collection-response` golden: an array of arrays, or of maps, of an inline item
 * is decoded with every level it has.
 */
class NestedCollectionResponseRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun anArrayOfArraysOfAnInlineObjectIsDecoded(): Unit = runBlocking {
        assertEquals<Any?>(
            listOf(listOf(Arrays.Get.Item("x")), listOf(Arrays.Get.Item("y"))),
            api("""[[{"a":"x"}],[{"a":"y"}]]""").arrays.get(),
        )
    }

    @Test
    fun anArrayOfMapsOfAnInlineObjectIsDecoded(): Unit = runBlocking {
        assertEquals<Any?>(
            listOf(mapOf("k" to Maps.Get.Value("x")), emptyMap()),
            api("""[{"k":{"a":"x"}},{}]""").maps.get(),
        )
    }

    @Test
    fun anArrayOfArraysOfArraysOfAnInlineEnumIsDecoded(): Unit = runBlocking {
        assertEquals<Any?>(
            listOf(listOf(listOf(Enums.Get.Item.X, Enums.Get.Item.Y), emptyList())),
            api("""[[["x","y"],[]]]""").enums.get(),
        )
    }

    @Test
    fun anArrayOfArraysInACaseOfASealedResponseIsDecoded(): Unit = runBlocking {
        val ok = assertIs<Sealed.Get.Response.Ok>(api("""[[{"a":"x"}],[{"a":"y"}]]""").sealed.get())
        assertEquals<Any?>(listOf(listOf(Sealed.Get.Response.Item("x")), listOf(Sealed.Get.Response.Item("y"))), ok.value)
    }
}
