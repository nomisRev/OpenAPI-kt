package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.json.pointer.request.body.Api
import io.github.nomisrev.render.test.client.json.pointer.request.body.Orders
import io.github.nomisrev.render.test.client.json.pointer.request.body.Parcel
import io.github.nomisrev.render.test.client.json.pointer.request.body.Reports
import io.github.nomisrev.render.test.client.json.pointer.request.body.Shapes
import io.github.nomisrev.render.test.client.json.pointer.request.body.Tags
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Runtime check for the `client/json-pointer-request-body` golden: an operation whose request body is the schema of
 * the body of another operation, by a JSON Pointer, sends the JSON that operation sends. Where the other operation
 * takes its body as arguments, both take the same arguments; where it declares a class, both take that class.
 */
class JsonPointerRequestBodyRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun api(response: String = "", status: HttpStatusCode = HttpStatusCode.NoContent) =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond(response, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun sent(): List<Pair<String, String>> = requests.map { request ->
        val body = assertIs<TextContent>(request.body)
        assertEquals(ContentType.Application.Json, body.contentType.withoutParameters())
        request.url.encodedPath to body.text
    }

    @Test
    fun bothOperationsTakeTheSameArgumentsAndSendTheSameJson(): Unit = runBlocking {
        val api = api()
        api.orders.post(item = "book", quantity = 2L, recipient = Orders.Post.Recipient("Ada"))
        // The arguments of the operation that refers are its own: its `Recipient` is a class of its own.
        api.orders.draft.post(item = "book", quantity = 2L, recipient = Orders.Draft.Post.Recipient("Ada"))
        val json = """{"item":"book","quantity":2,"recipient":{"name":"Ada"}}"""
        assertEquals(listOf("/orders" to json, "/orders/draft" to json), sent())
    }

    @Test
    fun anArgumentThatIsLeftOutIsLeftOutOfTheJsonOfBoth(): Unit = runBlocking {
        val api = api()
        api.orders.post(item = "book")
        api.orders.draft.post(item = "book")
        api.orders.post()
        api.orders.draft.post()
        assertEquals(
            listOf("/orders" to """{"item":"book"}""", "/orders/draft" to """{"item":"book"}""", "/orders" to "{}", "/orders/draft" to "{}"),
            sent(),
        )
    }

    @Test
    fun aResponseThatPointsToTheBodyIsReadAsItsOwnClass(): Unit = runBlocking {
        val last: Orders.Last.Get.Response =
            api("""{"item":"book","quantity":2,"recipient":{"name":"Ada"}}""", HttpStatusCode.OK).orders.last.get()
        assertEquals(Orders.Last.Get.Response("book", 2L, Orders.Last.Get.Response.Recipient("Ada")), last)
    }

    @Test
    fun aSchemaHoldsTheClassOfTheArgumentOfTheOperation(): Unit = runBlocking {
        val recipient = Orders.Post.Recipient("Ada")
        val parcel = api("""{"recipient":{"name":"Ada"},"quantity":2}""", HttpStatusCode.OK).parcels.get()
        assertEquals(Parcel(recipient, 2L), parcel)
        requests.clear()
        // What a schema holds is what the operation takes: one type.
        api().orders.post(recipient = parcel.recipient)
        assertEquals(listOf("/orders" to """{"recipient":{"name":"Ada"}}"""), sent())
    }

    @Test
    fun theItemOfABodyThatIsAListIsShared(): Unit = runBlocking {
        val api = api()
        val items: List<Tags.Post.Item> = listOf(Tags.Post.Item("a"), Tags.Post.Item("b"))
        api.tags.post(items)
        api.tags.bulk.post(items)
        api.tags.one.post(items.first())
        val json = """[{"label":"a"},{"label":"b"}]"""
        assertEquals(listOf("/tags" to json, "/tags/bulk" to json, "/tags/one" to """{"label":"a"}"""), sent())
    }

    @Test
    fun theBodyOfTwoMediaTypesAndTheUnionAreShared(): Unit = runBlocking {
        val api = api()
        val report = Reports.Post.Body("Q1")
        api.reports.post(report, Reports.Post.RequestType.Json)
        api.reports.copy.post(report)
        val circle: Shapes.Post.Body = Shapes.Post.Body.Circle(1.5)
        api.shapes.post(circle)
        api.shapes.again.post(circle)
        assertEquals(
            listOf(
                "/reports" to """{"title":"Q1"}""",
                "/reports/copy" to """{"title":"Q1"}""",
                "/shapes" to """{"kind":"circle","radius":1.5}""",
                "/shapes/again" to """{"kind":"circle","radius":1.5}""",
            ),
            sent(),
        )
    }
}
