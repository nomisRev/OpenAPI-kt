package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.response.ranges.Api
import io.github.nomisrev.render.test.client.response.ranges.Widgets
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
 * Runtime check for the `client/response-ranges` golden: the inline body of a range of statuses (`2XX`) is the class
 * `Body` of the case of that range, `Status2XX.Body`. It was `Status2XX.Status2XXBody`, the name of the case twice.
 */
class ResponseRangesRuntimeTest {
    private fun api(status: HttpStatusCode, body: String) =
        Api(HttpClient(MockEngine {
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun theInlineBodyOfARangeIsTheBodyOfItsCase(): Unit = runBlocking {
        val accepted = api(HttpStatusCode.Accepted, """{"id":"a","version":2}""").widgets.get.json()
        assertEquals(
            Widgets.Get.JsonResponse.Status2XX(HttpStatusCode.Accepted, Widgets.Get.JsonResponse.Status2XX.Body("a", 2)),
            accepted,
        )
        val failed = api(HttpStatusCode.BadGateway, """{"message":"down"}""").widgets.get.json()
        assertEquals(Widgets.Get.Status5XX(HttpStatusCode.BadGateway, Widgets.Get.Status5XX.Body("down")), failed)
    }
}
