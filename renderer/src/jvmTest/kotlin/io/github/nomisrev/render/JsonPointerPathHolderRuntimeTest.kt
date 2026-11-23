package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.json.pointer.path.holder.Accounts
import io.github.nomisrev.render.test.client.json.pointer.path.holder.Api
import io.github.nomisrev.render.test.client.json.pointer.path.holder.Desk
import io.github.nomisrev.render.test.client.json.pointer.path.holder.Pick
import io.github.nomisrev.render.test.client.json.pointer.path.holder.UnionSerializationException
import io.github.nomisrev.render.test.client.json.pointer.path.holder.V1
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.JsonConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/json-pointer-path-holder` golden: what refers into an operation below an enum path
 * parameter holds the classes the holder of the parameter declares, so one value is read from a schema, sent through
 * the operation of two values of the parameter, and read back from them.
 */
class JsonPointerPathHolderRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun api(response: String = "", status: HttpStatusCode = HttpStatusCode.NoContent) =
        Api(HttpClient(MockEngine { request ->
            requests += request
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

    /** The path, with its query, and the body of each request. */
    private fun sent(): List<Pair<String, String?>> = requests.map { request ->
        request.url.encodedPathAndQuery to (request.body as? TextContent)?.text
    }

    private val body = V1.Service.Post.Body("i", V1.Service.Post.Body.Recipient("r"))
    private val receipt = V1.Service.Post.Response.OkBody("1", V1.Service.Post.Response.OkBody.Owner("o"))

    @Test
    fun aSchemaHoldsTheClassesOfTheHolderWhichTheOperationOfEveryValueTakesAndReturns(): Unit = runBlocking {
        val desk = ok(
            """{"body":{"item":"i","recipient":{"name":"r"}},"recipient":{"name":"r"},"sort":"age","service":"bulk",
               "receipt":{"id":"1","owner":{"name":"o"}},"owner":{"name":"o"},"problem":{"message":"gone"},
               "account":{"balance":"3"}}"""
        ).desks.get()
        assertEquals(
            Desk(
                body = body,
                recipient = V1.Service.Post.Body.Recipient("r"),
                sort = V1.Service.Post.Sort.Age,
                // The parameter itself is a step per value and has no class: the schema declares its own.
                service = Desk.Service.Bulk,
                receipt = receipt,
                owner = V1.Service.Post.Response.OkBody.Owner("o"),
                problem = V1.Service.Post.Response.NotFoundBody("gone"),
                account = Accounts.Id.Post.Response("3"),
            ),
            desk,
        )
        requests.clear()
        // One value of each through the steps of two values.
        val found = ok("""{"id":"1","owner":{"name":"o"}}""")
        val json = V1.Service.Post.RequestType.Json
        assertEquals(V1.Service.Post.Response.Ok(desk.receipt!!), found.v1.payments.post(desk.body!!, json, sort = desk.sort))
        assertEquals(V1.Service.Post.Response.Ok(desk.receipt!!), found.v1.bulk.post(desk.body!!, json, sort = desk.sort))
        val missing = api("""{"message":"gone"}""", HttpStatusCode.NotFound)
        assertEquals(V1.Service.Post.Response.NotFound(desk.problem!!), missing.v1.payments.post(desk.body!!, json))
        assertEquals(V1.Service.Post.Response.NotFound(desk.problem!!), missing.v1.bulk.post(desk.body!!, json))
        val sentBody = """{"item":"i","recipient":{"name":"r"}}"""
        assertEquals(
            listOf<Pair<String, String?>>(
                "/v1/payments?sort=age" to sentBody,
                "/v1/bulk?sort=age" to sentBody,
                "/v1/payments" to sentBody,
                "/v1/bulk" to sentBody,
            ),
            sent(),
        )
        // The values of the enum, and the step for an integer, return the one class of the holder.
        val account = ok("""{"balance":"3"}""")
        assertEquals(desk.account, account.accounts.me.post())
        assertEquals(desk.account, account.accounts.all.post())
        assertEquals(desk.account, account.accounts.id(7).post())
    }

    @Test
    fun aResponseIsReadAsTheClassOfTheHolder(): Unit = runBlocking {
        val readBody: V1.Service.Post.Body = ok("""{"item":"i","recipient":{"name":"r"}}""").copies.body.get()
        assertEquals(body, readBody)
        val sort: V1.Service.Post.Sort = ok(""""name"""").copies.sort.get()
        assertEquals(V1.Service.Post.Sort.Name, sort)
        val readReceipt: V1.Service.Post.Response.OkBody = ok("""{"id":"1","owner":{"name":"o"}}""").copies.receipt.get()
        assertEquals(receipt, readReceipt)
        val owner: V1.Service.Post.Response.OkBody.Owner = ok("""{"name":"o"}""").copies.owner.get()
        assertEquals(V1.Service.Post.Response.OkBody.Owner("o"), owner)
    }

    @Test
    fun aRequestBodyTakesTheClassOfTheHolder(): Unit = runBlocking {
        val api = api()
        api.copies.body.post(body)
        api.copies.sort.post(V1.Service.Post.Sort.Age)
        api.copies.receipt.post(receipt)
        api.copies.owner.post(V1.Service.Post.Response.OkBody.Owner("o"))
        assertEquals(
            listOf<Pair<String, String?>>(
                "/copies/body" to """{"item":"i","recipient":{"name":"r"}}""",
                "/copies/sort" to """"age"""",
                "/copies/receipt" to """{"id":"1","owner":{"name":"o"}}""",
                "/copies/owner" to """{"name":"o"}""",
            ),
            sent(),
        )
    }

    @Test
    fun aUnionReadsTheCaseOfAClassOfTheHolder(): Unit = runBlocking {
        assertEquals<Any?>(Pick.Body.Get.Response.CaseBody(body), ok("""{"item":"i","recipient":{"name":"r"}}""").pick.body.get())
        assertEquals<Any?>(Pick.Body.Get.Response.Held(body), ok("""{"held":{"item":"i","recipient":{"name":"r"}}}""").pick.body.get())
        assertEquals<Any?>(Pick.Body.Get.Response.Other("x"), ok("""{"other":"x"}""").pick.body.get())
        assertEquals<Any?>(Pick.Sort.Get.Response.CaseSort(V1.Service.Post.Sort.Age), ok(""""age"""").pick.sort.get())
        assertEquals<Any?>(Pick.Sort.Get.Response.Held(V1.Service.Post.Sort.Name), ok("""{"held":"name"}""").pick.sort.get())
        assertEquals<Any?>(Pick.Receipt.Get.Response.CaseOkBody(receipt), ok("""{"id":"1","owner":{"name":"o"}}""").pick.receipt.get())
        assertEquals<Any?>(Pick.Receipt.Get.Response.Held(receipt), ok("""{"held":{"id":"1","owner":{"name":"o"}}}""").pick.receipt.get())
        val owner = V1.Service.Post.Response.OkBody.Owner("o")
        assertEquals<Any?>(Pick.Owner.Get.Response.CaseOwner(owner), ok("""{"name":"o"}""").pick.owner.get())
        assertEquals<Any?>(Pick.Owner.Get.Response.Held(owner), ok("""{"held":{"name":"o"}}""").pick.owner.get())
        assertEquals<Any?>(Pick.Owner.Get.Response.Other("x"), ok("""{"other":"x"}""").pick.owner.get())
        // A value of no case is refused by the union, not by a case that was never asked.
        assertRefused { ok("""{"zzz":1}""").pick.body.get() }
        assertRefused { ok("""{"zzz":1}""").pick.sort.get() }
        assertRefused { ok("""{"zzz":1}""").pick.receipt.get() }
        assertRefused { ok("""{"zzz":1}""").pick.owner.get() }
    }
}
