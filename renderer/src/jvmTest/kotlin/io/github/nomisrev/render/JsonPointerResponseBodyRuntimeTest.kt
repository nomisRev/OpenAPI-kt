package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.json.pointer.response.body.Api
import io.github.nomisrev.render.test.client.json.pointer.response.body.Orders
import io.github.nomisrev.render.test.client.json.pointer.response.body.Pets
import io.github.nomisrev.render.test.client.json.pointer.response.body.Projects
import io.github.nomisrev.render.test.client.json.pointer.response.body.Reports
import io.github.nomisrev.render.test.client.json.pointer.response.body.Summary
import io.github.nomisrev.render.test.client.json.pointer.response.body.Tags
import io.github.nomisrev.render.test.client.json.pointer.response.body.Users
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/json-pointer-response-body` golden: the type an operation declares for the body of
 * a response is the type of every operation and schema that refers to that body by a JSON Pointer, so the response of
 * the operation that declares it and of the one that refers to it decode to equal values of one type.
 */
class JsonPointerResponseBodyRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun api(response: String, status: HttpStatusCode = HttpStatusCode.OK, mediaType: String = "application/json") =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond(response, status, headersOf(HttpHeaders.ContentType, mediaType))
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun paths(): List<String> = requests.map { it.url.encodedPath }

    @Test
    fun bothRepresentationsAndThePointerDecodeTheSameModel(): Unit = runBlocking {
        val client = api("""{"title":"Milo"}""")
        val json: Pets.Get.Response = client.pets.get.json()
        assertEquals("application/json", requests.last().headers[HttpHeaders.Accept])
        val vendor: Pets.Get.Response = api("""{"title":"Milo"}""", mediaType = "application/vnd.api+json").pets.get.vndApiJson()
        assertEquals("application/vnd.api+json", requests.last().headers[HttpHeaders.Accept])
        val featured: Pets.Get.Response = client.featured.get()
        assertEquals(Pets.Get.Response("Milo"), json)
        assertEquals(json, vendor)
        assertEquals(json, featured)
    }

    @Test
    fun theBodyOfTheOneResponseIsWhatBothOperationsReturn(): Unit = runBlocking {
        val json = """{"id":7,"name":"Ada","company":{"name":"ACME"}}"""
        val user: Users.IdPath.Get.Response = api(json).users.id("7").get()
        val me: Users.IdPath.Get.Response = api(json).me.get()
        assertEquals(Users.IdPath.Get.Response(7L, "Ada", Users.IdPath.Get.Response.Company("ACME")), user)
        assertEquals(user, me)
        assertEquals(listOf("/users/7", "/me"), paths())
    }

    @Test
    fun aBodyOfSeveralResponsesIsHeldByACaseOfEachOperation(): Unit = runBlocking {
        val json = """{"id":"o1","lines":[{"sku":"a"}]}"""
        val body = Orders.Get.Response.OkBody("o1", listOf(Orders.Get.Response.OkBody.Lines("a")))
        assertEquals<Any?>(Orders.Get.Response.Ok(body), api(json).orders.get())
        // The other operation has its own result, whose case holds the body of the first: one type for the value.
        assertEquals<Any?>(Orders.Latest.Get.Response.Ok(body), api(json).orders.latest.get())
        assertEquals(listOf("/orders", "/orders/latest"), paths())
    }

    @Test
    fun theBodiesOfAnErrorAndOfTheDefaultAreSharedToo(): Unit = runBlocking {
        val notFound = Orders.Get.Response.NotFoundBody("gone")
        val missing = """{"message":"gone"}"""
        assertEquals<Any?>(Orders.Get.Response.NotFound(notFound), api(missing, HttpStatusCode.NotFound).orders.get())
        assertEquals<Any?>(
            Orders.Latest.Get.Response.NotFound(notFound),
            api(missing, HttpStatusCode.NotFound).orders.latest.get(),
        )
        val failed = Orders.Get.Response.DefaultBody(3L)
        val error = HttpStatusCode.InternalServerError
        assertEquals<Any?>(Orders.Get.Response.Default(error, failed), api("""{"code":3}""", error).orders.get())
        assertEquals<Any?>(
            Orders.Latest.Get.Response.Default(error, failed),
            api("""{"code":3}""", error).orders.latest.get(),
        )
    }

    @Test
    fun aTypeInsideABodyIsWhatAReferenceToItReturns(): Unit = runBlocking {
        val company: Users.IdPath.Get.Response.Company = api("""{"name":"ACME"}""").companies.get()
        assertEquals(Users.IdPath.Get.Response.Company("ACME"), company)
        val lines: List<Orders.Get.Response.OkBody.Lines> = api("""[{"sku":"a"},{"sku":"b"}]""").lines.get()
        assertEquals(listOf(Orders.Get.Response.OkBody.Lines("a"), Orders.Get.Response.OkBody.Lines("b")), lines)
        // The case of `GET /projects` is still the body: only `owner` inside it is referred to.
        val owner: Projects.Get.Response.Ok.Owner = api("""{"name":"Ada"}""").owners.get()
        assertEquals<Any?>(Projects.Get.Response.Ok(owner), api("""{"owner":{"name":"Ada"}}""").projects.get())
    }

    @Test
    fun theItemOfABodyThatIsAListIsShared(): Unit = runBlocking {
        val tags: List<Tags.Get.Item> = api("""[{"label":"a"}]""").tags.get()
        val first: Tags.Get.Item = api("""{"label":"a"}""").tags.first.get()
        assertEquals(listOf(first), tags)
        assertEquals(listOf("/tags", "/tags/first"), paths())
    }

    @Test
    fun theBodyOfOneMediaTypeIsShared(): Unit = runBlocking {
        val latest: Reports.Get.JsonResponse.OkJsonBody = api("""{"title":"Q1"}""").reports.latest.get()
        assertEquals<Any?>(Reports.Get.JsonResponse.Ok(latest), api("""{"title":"Q1"}""").reports.get.json())
        assertEquals("application/json", requests.last().headers[HttpHeaders.Accept])
        assertEquals(Reports.Get.XmlResponse.Ok(latest), api("""{"title":"Q1"}""").reports.get.xml())
        assertEquals("application/xml", requests.last().headers[HttpHeaders.Accept])
    }

    @Test
    fun aSchemaHoldsTheBodiesOfTheOperations(): Unit = runBlocking {
        val summary = api(
            """{"user":{"id":7},"order":{"id":"o1"},"problem":{"message":"gone"}}"""
        ).overview.get()
        val expected = Summary(
            user = Users.IdPath.Get.Response(7L),
            order = Orders.Get.Response.OkBody("o1"),
            problem = Orders.Get.Response.NotFoundBody("gone"),
        )
        assertEquals(expected, summary)
    }
}
