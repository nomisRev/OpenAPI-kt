package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.admits.`inline`.items.Api
import io.github.nomisrev.render.test.client.union.admits.`inline`.items.Records.Get.Response.UnprocessableEntity
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/union-admits-inline-items` golden: the case of an inline union of a response is asked
 * whether it admits the value, and asks the inline objects of its array.
 */
class UnionAdmitsInlineItemsRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, HttpStatusCode.UnprocessableEntity, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun theCaseWithAnArrayOfInlineObjectsIsAskedWithItsItems(): Unit = runBlocking {
        assertEquals(
            UnprocessableEntity.One("t", listOf(UnprocessableEntity.One.InvalidParameters("n", "r"))),
            api("""{"title":"t","invalid_parameters":[{"name":"n","reason":"r"}]}""").records.get(),
        )
        assertEquals(UnprocessableEntity.Two("t", "d"), api("""{"title":"t","detail":"d"}""").records.get())
    }
}
