package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.long.array.item.name.Api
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

/**
 * Runtime check for the `client/long-array-item-name` golden: the items of an array are decoded whether their class
 * is named from its properties or, with too many of them for a file name, from its place.
 */
class LongArrayItemNameRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun itemsNamedFromTheirPropertiesAreDecoded(): Unit = runBlocking {
        assertEquals(listOf("a", "b"), api("""[{"id":1,"name":"a"},{"id":2,"name":"b"}]""").few.get().map { it.name })
    }

    @Test
    fun itemsNamedFromTheirPlaceAreDecoded(): Unit = runBlocking {
        val items = api("""[{"property_number_1":1,"property_number_30":30},{}]""").many.get()
        assertEquals(listOf<Long?>(1, null), items.map { it.propertyNumber1 })
        assertEquals(listOf<Long?>(30, null), items.map { it.propertyNumber30 })
    }
}
