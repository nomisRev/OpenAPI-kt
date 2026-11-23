package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.json.pointer.parameter.Api
import io.github.nomisrev.render.test.client.json.pointer.parameter.Criteria
import io.github.nomisrev.render.test.client.json.pointer.parameter.Hidden
import io.github.nomisrev.render.test.client.json.pointer.parameter.Owned
import io.github.nomisrev.render.test.client.json.pointer.parameter.Shared
import io.github.nomisrev.render.test.client.json.pointer.parameter.UnionSerializationException
import io.github.nomisrev.render.test.client.json.pointer.parameter.Volumes
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.JsonConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/json-pointer-parameter` golden: a parameter or a form field whose schema is a pointer
 * to an enum, an object or a list of an enum is sent as the schema written in place, whether the pointer leads into
 * a component (`shared`), into the body of an operation that declares classes for it (`owned`), or into one that is
 * not generated (`hidden`). The requests of the three are the same, but for their path.
 */
class JsonPointerParameterRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()
    private val bodies = mutableListOf<String>()

    private fun api(response: String = "", status: HttpStatusCode = HttpStatusCode.NoContent) =
        Api(HttpClient(MockEngine { request ->
            requests += request
            bodies += request.body.toByteArray().decodeToString()
            respond(response, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun ok(response: String) = api(response, HttpStatusCode.OK)

    /** The union refuses the value: no case was selected for it, so the error is not the one of a case. */
    private fun assertRefused(read: suspend () -> Any?) {
        val error = assertFailsWith<JsonConvertException> { runBlocking { read() } }
        val causes = generateSequence<Throwable>(error) { it.cause }.toList()
        assertTrue(causes.any { it is UnionSerializationException }, "Expected the error of the union, but was: $causes")
    }

    /** The four requests of [place] were sent as the schemas written in place send them. */
    private fun assertSent(place: String) {
        assertEquals(
            listOf(
                "/$place/search?status=active&range%5Bfrom%5D=1&range%5Bto%5D=2&from=3&to=4&kinds=a&kinds=b",
                "/$place/by/archived",
                "/$place/items/a,b",
                "/$place/form",
            ),
            requests.map { it.url.encodedPathAndQuery },
        )
        val search = requests.first()
        assertEquals("archived", search.headers["X-Status"])
        assertEquals("from,5,to,6", search.headers["X-Range"])
        assertEquals("b,a", search.headers["X-Kinds"])
        assertEquals(ContentType.Application.FormUrlEncoded, requests.last().body.contentType?.withoutParameters())
        assertEquals("status=active&range%5Bfrom%5D=1&range%5Bto%5D=2&from=3&to=4&kinds=a&kinds=b", bodies.last())
        assertEquals(listOf("", "", ""), bodies.dropLast(1))
    }

    @Test
    fun aPointerIntoAComponentIsSentAsItsTypeWrittenInPlace(): Unit = runBlocking {
        val api = api()
        val kinds = listOf(Criteria.Kinds.A, Criteria.Kinds.B)
        api.shared.search.get(
            status = Criteria.Status.Active,
            range = Criteria.Range(1, 2),
            window = Criteria.Range(3, 4),
            kinds = kinds,
            xStatus = Criteria.Status.Archived,
            xRange = Criteria.Range(5, 6),
            xKinds = kinds.reversed(),
        )
        api.shared.`by`.archived.get()
        api.shared.items.kinds(kinds).get()
        api.shared.form.post(status = Criteria.Status.Active, range = Criteria.Range(1, 2), window = Criteria.Range(3, 4), kinds = kinds)
        assertSent("shared")
    }

    @Test
    fun aPointerIntoTheBodyOfAnOperationIsSentAsTheClassThatOperationReturns(): Unit = runBlocking {
        // The values the operation returns are the ones the parameters take: one type.
        val volume = ok("""{"status":"active","range":{"from":1,"to":2},"kinds":["a","b"]}""").volumes.get()
        assertEquals(
            Volumes.Get.Response(
                Volumes.Get.Response.Status.Active,
                Volumes.Get.Response.Range(1, 2),
                listOf(Volumes.Get.Response.Kinds.A, Volumes.Get.Response.Kinds.B),
            ),
            volume,
        )
        requests.clear()
        bodies.clear()
        val api = api()
        val kinds = volume.kinds!!
        api.owned.search.get(
            status = volume.status,
            range = volume.range,
            window = Volumes.Get.Response.Range(3, 4),
            kinds = kinds,
            xStatus = Volumes.Get.Response.Status.Archived,
            xRange = Volumes.Get.Response.Range(5, 6),
            xKinds = kinds.reversed(),
        )
        api.owned.`by`.archived.get()
        api.owned.items.kinds(kinds).get()
        api.owned.form.post(status = volume.status, range = volume.range, window = Volumes.Get.Response.Range(3, 4), kinds = kinds)
        assertSent("owned")
    }

    @Test
    fun aPointerIntoAnOperationThatIsNotGeneratedIsSentAsItsOwnClass(): Unit = runBlocking {
        val api = api()
        api.hidden.search.get(
            status = Hidden.Search.Get.Status.Active,
            range = Hidden.Search.Get.Range(1, 2),
            window = Hidden.Search.Get.Window(3, 4),
            kinds = listOf(Hidden.Search.Get.Kinds.A, Hidden.Search.Get.Kinds.B),
            xStatus = Hidden.Search.Get.XStatus.Archived,
            xRange = Hidden.Search.Get.XRange(5, 6),
            xKinds = listOf(Hidden.Search.Get.XKinds.B, Hidden.Search.Get.XKinds.A),
        )
        api.hidden.`by`.archived.get()
        api.hidden.items.kinds(listOf(Hidden.Items.KindsPath.Kinds.A, Hidden.Items.KindsPath.Kinds.B)).get()
        api.hidden.form.post(
            status = Hidden.Form.Post.Body.Status.Active,
            range = Hidden.Form.Post.Body.Range(1, 2),
            window = Hidden.Form.Post.Body.Window(3, 4),
            kinds = listOf(Hidden.Form.Post.Body.Kinds.A, Hidden.Form.Post.Body.Kinds.B),
        )
        assertSent("hidden")
    }

    @Test
    fun aUnionReadsTheCaseOfAPointer(): Unit = runBlocking {
        assertEquals<Any?>(Shared.Pick.Get.Response.CaseStatus(Criteria.Status.Active), ok(""""active"""").shared.pick.get())
        assertEquals<Any?>(Shared.Pick.Get.Response.CaseRange(Criteria.Range(1, 2)), ok("""{"from":1,"to":2}""").shared.pick.get())
        assertEquals<Any?>(Shared.Pick.Get.Response.CaseElse("x"), ok("""{"other":"x"}""").shared.pick.get())
        assertEquals<Any?>(Owned.Pick.Get.Response.CaseStatus(Volumes.Get.Response.Status.Active), ok(""""active"""").owned.pick.get())
        assertEquals<Any?>(Owned.Pick.Get.Response.CaseRange(Volumes.Get.Response.Range(1, 2)), ok("""{"from":1,"to":2}""").owned.pick.get())
        assertEquals<Any?>(Owned.Pick.Get.Response.CaseElse("x"), ok("""{"other":"x"}""").owned.pick.get())
        assertEquals<Any?>(Hidden.Pick.Get.Response.ActiveOrArchived.Active, ok(""""active"""").hidden.pick.get())
        assertEquals<Any?>(Hidden.Pick.Get.Response.FromAndTo(1, 2), ok("""{"from":1,"to":2}""").hidden.pick.get())
        assertEquals<Any?>(Hidden.Pick.Get.Response.CaseElse("x"), ok("""{"other":"x"}""").hidden.pick.get())
        // A value of no case is refused by the union, not by a case that was never asked.
        assertRefused { ok("""{"zzz":1}""").shared.pick.get() }
        assertRefused { ok("""{"zzz":1}""").owned.pick.get() }
        assertRefused { ok("""{"zzz":1}""").hidden.pick.get() }
        assertRefused { ok("""7""").shared.pick.get() }
    }
}
