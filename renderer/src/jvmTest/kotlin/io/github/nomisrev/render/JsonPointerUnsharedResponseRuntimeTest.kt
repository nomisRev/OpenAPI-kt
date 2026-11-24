package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.json.pointer.unshared.response.Api
import io.github.nomisrev.render.test.client.json.pointer.unshared.response.Copies
import io.github.nomisrev.render.test.client.json.pointer.unshared.response.Desk
import io.github.nomisrev.render.test.client.json.pointer.unshared.response.Pick
import io.github.nomisrev.render.test.client.json.pointer.unshared.response.Problems
import io.github.nomisrev.render.test.client.json.pointer.unshared.response.Snapshots
import io.github.nomisrev.render.test.client.json.pointer.unshared.response.UnionSerializationException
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
import io.ktor.serialization.JsonConvertException
import io.ktor.serialization.kotlinx.KotlinxSerializationConverter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/json-pointer-unshared-response` golden: a value goes through every class that is
 * declared where a `$ref` stands, for the body of a response whose operation declares no class for it (it is not
 * generated, or it does not read that media type), and through the class of a body that an operation does declare.
 */
class JsonPointerUnsharedResponseRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun api(response: String = "", status: HttpStatusCode = HttpStatusCode.NoContent, contentType: String = "application/json") =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond(response, status, headersOf(HttpHeaders.ContentType, contentType))
        }) {
            install(ContentNegotiation) {
                json()
                // No XML format is on the test classpath: the body labelled XML is read as the JSON it is written as.
                register(ContentType.Application.Xml, KotlinxSerializationConverter(Json))
            }
        })

    private fun ok(response: String) = api(response, HttpStatusCode.OK)

    /** The union refuses the value: no case was selected for it, so the error is not the one of a case. */
    private fun assertRefused(read: suspend () -> Any?) {
        val error = assertFailsWith<JsonConvertException> { runBlocking { read() } }
        val causes = generateSequence<Throwable>(error) { it.cause }.toList()
        assertTrue(causes.any { it is UnionSerializationException }, "Expected the error of the union, but was: $causes")
    }

    /** The path and the body of each request. */
    private fun sent(): List<Pair<String, String?>> = requests.map { request ->
        request.url.encodedPathAndQuery to (request.body as? TextContent)?.text
    }

    @Test
    fun aSchemaHoldsACopyOfEachBodyWithoutAClassAndTheClassOfTheBodyThatHasOne(): Unit = runBlocking {
        val desk = ok(
            """{"volume":{"id":"v1","region":"nyc"},"region":"ams","detail":{"detail":"gone"},"snapshot":{"name":"s"}}"""
        ).desks.get()
        assertEquals(
            Desk(
                volume = Desk.Volume("v1", Desk.Volume.Region.Nyc),
                region = Desk.Region.Ams,
                detail = Problems.Get.Response.XmlNotFound.NotFoundXmlBody("gone"),
                snapshot = Snapshots.Get.Response("s"),
            ),
            desk,
        )
        // What the schema holds is what the operation returns: one type.
        val snapshot: Snapshots.Get.Response = ok("""{"name":"s"}""").snapshots.get()
        assertEquals(desk.snapshot, snapshot)
    }

    @Test
    fun aNotFoundIsTheCaseOfItsMediaType(): Unit = runBlocking {
        assertEquals<Any?>(
            Problems.Get.Response.JsonNotFound("gone"),
            api("""{"message":"gone"}""", HttpStatusCode.NotFound).problems.get(),
        )
        assertEquals<Any?>(
            Problems.Get.Response.XmlNotFound(Problems.Get.Response.XmlNotFound.NotFoundXmlBody("gone")),
            api("""{"detail":"gone"}""", HttpStatusCode.NotFound, "application/xml").problems.get(),
        )
    }

    @Test
    fun aResponseIsReadAsItsOwnClass(): Unit = runBlocking {
        val volume: Copies.Volume.Get.Response = ok("""{"id":"v1","region":"nyc"}""").copies.volume.get()
        assertEquals(Copies.Volume.Get.Response("v1", Copies.Volume.Get.Response.Region.Nyc), volume)
        val region: Copies.Region.Get.Response = ok(""""ams"""").copies.region.get()
        assertEquals(Copies.Region.Get.Response.Ams, region)
        // The XML body of the `404` of `GET /problems`, which is a case of its own there.
        val detail: Problems.Get.Response.XmlNotFound.NotFoundXmlBody = ok("""{"detail":"gone"}""").copies.detail.get()
        assertEquals(Problems.Get.Response.XmlNotFound.NotFoundXmlBody("gone"), detail)
        // The body of `GET /snapshots`.
        val snapshot: Snapshots.Get.Response = ok("""{"name":"s"}""").copies.snapshot.get()
        assertEquals(Snapshots.Get.Response("s"), snapshot)
    }

    @Test
    fun aRequestBodySendsTheJsonOfTheTarget(): Unit = runBlocking {
        val api = api()
        api.copies.volume.post(id = "v1", region = Copies.Volume.Post.Region.Nyc)
        api.copies.region.post(Copies.Region.Post.Body.Ams)
        api.copies.detail.post(Problems.Get.Response.XmlNotFound.NotFoundXmlBody("gone"))
        api.copies.snapshot.post(Snapshots.Get.Response("s"))
        assertEquals(
            listOf<Pair<String, String?>>(
                "/copies/volume" to """{"id":"v1","region":"nyc"}""",
                "/copies/region" to """"ams"""",
                "/copies/detail" to """{"detail":"gone"}""",
                "/copies/snapshot" to """{"name":"s"}""",
            ),
            sent(),
        )
    }

    @Test
    fun aUnionReadsTheCaseOfACopyByItsKeys(): Unit = runBlocking {
        assertEquals<Any?>(
            Pick.Volume.Get.Response.IdAndRegion("v1", Pick.Volume.Get.Response.IdAndRegion.Region.Nyc),
            ok("""{"id":"v1","region":"nyc"}""").pick.volume.get(),
        )
        assertEquals<Any?>(
            Pick.Volume.Get.Response.Held(Pick.Volume.Get.Response.Held.Held("v1", Pick.Volume.Get.Response.Held.Held.Region.Ams)),
            ok("""{"held":{"id":"v1","region":"ams"}}""").pick.volume.get(),
        )
        assertEquals<Any?>(Pick.Volume.Get.Response.Other("x"), ok("""{"other":"x"}""").pick.volume.get())
        val detail = Problems.Get.Response.XmlNotFound.NotFoundXmlBody("gone")
        assertEquals<Any?>(Pick.Detail.Get.Response.CaseNotFoundXmlBody(detail), ok("""{"detail":"gone"}""").pick.detail.get())
        assertEquals<Any?>(Pick.Detail.Get.Response.Held(detail), ok("""{"held":{"detail":"gone"}}""").pick.detail.get())
        assertEquals<Any?>(Pick.Region.Get.Response.AmsOrNyc.Nyc, ok(""""nyc"""").pick.region.get())
        assertEquals<Any?>(Pick.Region.Get.Response.Held(Pick.Region.Get.Response.Held.Held.Ams), ok("""{"held":"ams"}""").pick.region.get())
        assertEquals<Any?>(Pick.Region.Get.Response.Other("x"), ok("""{"other":"x"}""").pick.region.get())
        // A value of no case is refused by the union, not by a case that was never asked.
        assertRefused { ok("""{"zzz":1}""").pick.volume.get() }
        assertRefused { ok("""{"zzz":1}""").pick.detail.get() }
        assertRefused { ok("""{"zzz":1}""").pick.region.get() }
    }

    @Test
    fun aUnionReadsTheCaseOfTheClassOfABody(): Unit = runBlocking {
        val snapshot = Snapshots.Get.Response("s")
        assertEquals<Any?>(Pick.Snapshot.Get.Response.CaseResponse(snapshot), ok("""{"name":"s"}""").pick.snapshot.get())
        assertEquals<Any?>(Pick.Snapshot.Get.Response.Held(snapshot), ok("""{"held":{"name":"s"}}""").pick.snapshot.get())
        assertEquals<Any?>(Pick.Snapshot.Get.Response.Other("x"), ok("""{"other":"x"}""").pick.snapshot.get())
        assertRefused { ok("""{"zzz":1}""").pick.snapshot.get() }
    }
}
