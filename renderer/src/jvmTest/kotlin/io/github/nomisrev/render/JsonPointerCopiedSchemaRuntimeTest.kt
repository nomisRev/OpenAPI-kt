package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.json.pointer.copied.schema.Admin
import io.github.nomisrev.render.test.client.json.pointer.copied.schema.Admins
import io.github.nomisrev.render.test.client.json.pointer.copied.schema.Api
import io.github.nomisrev.render.test.client.json.pointer.copied.schema.Copies
import io.github.nomisrev.render.test.client.json.pointer.copied.schema.Desk
import io.github.nomisrev.render.test.client.json.pointer.copied.schema.Items
import io.github.nomisrev.render.test.client.json.pointer.copied.schema.Packages
import io.github.nomisrev.render.test.client.json.pointer.copied.schema.Pick
import io.github.nomisrev.render.test.client.json.pointer.copied.schema.Teams
import io.github.nomisrev.render.test.client.json.pointer.copied.schema.UnionSerializationException
import io.github.nomisrev.render.test.client.json.pointer.copied.schema.Users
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
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/json-pointer-copied-schema` golden: a value goes through every class that is declared
 * where a `$ref` stands, for a target whose place declares no class of its own, and through every class of a
 * parameter that a reference has. What holds the targets sends and reads what it does without the references.
 */
class JsonPointerCopiedSchemaRuntimeTest {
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

    @Test
    fun aSchemaHoldsACopyOfEachTargetAndTheClassOfEachParameter(): Unit = runBlocking {
        val desk = ok(
            """{"member":{"office":{"floor":3}},"item":{"label":"a"},"problem":{"message":"gone"},"order":"desc",
               "created":{"title":"t"},"vendor":"BMW","sort":"age","field":"id","pkg":"y","rank":"low"}"""
        ).desks.get()
        assertEquals(
            Desk(
                member = Desk.Member(Desk.Member.Office(3L)),
                item = Desk.Item("a"),
                problem = Desk.Problem("gone"),
                order = Desk.Order.Desc,
                created = Desk.Created("t"),
                vendor = Desk.Vendor.BMW,
                sort = Users.Get.Sort.Age,
                `field` = Users.Get.Fields.Id,
                pkg = Packages.PkgPath.Pkg.Y,
                rank = Teams.Rank.Low,
            ),
            desk,
        )
        requests.clear()
        // What the schema holds is what the operations take: one type.
        val api = api()
        api.users.get(sort = desk.sort, fields = listOfNotNull(desk.`field`))
        api.packages.pkg(listOfNotNull(desk.pkg)).files.get()
        api.teams.get(rank = desk.rank)
        api.teams.post(rank = desk.rank)
        assertEquals(
            listOf<Pair<String, String?>>(
                "/users?sort=age&fields=id" to null,
                "/packages/y/files" to null,
                "/teams?rank=low" to null,
                "/teams?rank=low" to null,
            ),
            sent().map { it.first to it.second?.ifEmpty { null } },
        )
    }

    @Test
    fun aResponseIsReadAsItsOwnClass(): Unit = runBlocking {
        val member: Copies.Member.Get.Response = ok("""{"office":{"floor":3}}""").copies.member.get()
        assertEquals(Copies.Member.Get.Response(Copies.Member.Get.Response.Office(3L)), member)
        val problem: Copies.Problem.Get.Response = ok("""{"message":"gone"}""").copies.problem.get()
        assertEquals(Copies.Problem.Get.Response("gone"), problem)
        val vendor: Copies.Vendor.Get.Response = ok(""""TESLA"""").copies.vendor.get()
        assertEquals(Copies.Vendor.Get.Response.TESLA, vendor)
        // The enum of the query parameter of `GET /users`.
        val sort: Users.Get.Sort = ok(""""age"""").copies.sort.get()
        assertEquals(Users.Get.Sort.Age, sort)
    }

    @Test
    fun aRequestBodySendsTheJsonOfTheTarget(): Unit = runBlocking {
        val api = api()
        api.copies.member.post(office = Copies.Member.Post.Office(3L))
        api.copies.problem.post(message = "gone")
        api.copies.vendor.post(Copies.Vendor.Post.Body.BMW)
        api.copies.sort.post(Users.Get.Sort.Name)
        assertEquals(
            listOf<Pair<String, String?>>(
                "/copies/member" to """{"office":{"floor":3}}""",
                "/copies/problem" to """{"message":"gone"}""",
                "/copies/vendor" to """"BMW"""",
                "/copies/sort" to """"name"""",
            ),
            sent(),
        )
    }

    @Test
    fun aUnionReadsTheCaseOfACopyByItsKeys(): Unit = runBlocking {
        assertEquals<Any?>(Pick.Member.Get.Response.Office(Pick.Member.Get.Response.Office.Office(3L)), ok("""{"office":{"floor":3}}""").pick.member.get())
        assertEquals<Any?>(
            Pick.Member.Get.Response.Held(Pick.Member.Get.Response.Held.Held(Pick.Member.Get.Response.Held.Held.Office(3L))),
            ok("""{"held":{"office":{"floor":3}}}""").pick.member.get(),
        )
        assertEquals<Any?>(Pick.Member.Get.Response.Other("x"), ok("""{"other":"x"}""").pick.member.get())
        assertEquals<Any?>(Pick.Problem.Get.Response.Message("gone"), ok("""{"message":"gone"}""").pick.problem.get())
        assertEquals<Any?>(Pick.Problem.Get.Response.Held(Pick.Problem.Get.Response.Held.Held("gone")), ok("""{"held":{"message":"gone"}}""").pick.problem.get())
        // A value of no case is refused by the union, not by a case that was never asked.
        assertRefused { ok("""{"zzz":1}""").pick.member.get() }
        assertRefused { ok("""{"zzz":1}""").pick.problem.get() }
    }

    @Test
    fun aUnionReadsTheCaseOfAnEnumByItsKind(): Unit = runBlocking {
        assertEquals<Any?>(Pick.Vendor.Get.Response.TESLAOrBMW.BMW, ok(""""BMW"""").pick.vendor.get())
        assertEquals<Any?>(Pick.Vendor.Get.Response.Held(Pick.Vendor.Get.Response.Held.Held.TESLA), ok("""{"held":"TESLA"}""").pick.vendor.get())
        assertEquals<Any?>(Pick.Vendor.Get.Response.Other("x"), ok("""{"other":"x"}""").pick.vendor.get())
        // The case is the class of the parameter of `GET /users`.
        assertEquals<Any?>(Pick.Sort.Get.Response.CaseSort(Users.Get.Sort.Age), ok(""""age"""").pick.sort.get())
        assertEquals<Any?>(Pick.Sort.Get.Response.Held(Users.Get.Sort.Name), ok("""{"held":"name"}""").pick.sort.get())
        assertEquals<Any?>(Pick.Sort.Get.Response.Other("x"), ok("""{"other":"x"}""").pick.sort.get())
        assertRefused { ok("""{"zzz":1}""").pick.vendor.get() }
        assertRefused { ok("""{"zzz":1}""").pick.sort.get() }
    }

    @Test
    fun whatHoldsTheTargetsSendsAndReadsWhatItDoesWithoutTheReferences(): Unit = runBlocking {
        val admin = assertIs<Admins.Get.Response.Ok>(ok("""{"id":"1","office":{"floor":3}}""").admins.get())
        assertEquals(Admin("1", Admin.Office(3L)), admin.value)
        assertEquals(Admins.Get.Response.NotFound("gone"), api("""{"message":"gone"}""", HttpStatusCode.NotFound).admins.get())
        assertEquals(Items.Get.Response.NotFound("gone"), api("""{"message":"gone"}""", HttpStatusCode.NotFound).items.get())
        requests.clear()
        val api = api()
        api.items.post(title = "t")
        api.users.get(sort = Users.Get.Sort.Name, fields = listOf(Users.Get.Fields.Id, Users.Get.Fields.Name))
        api.vendors.tesla.delete()
        api.packages.pkg(listOf(Packages.PkgPath.Pkg.X, Packages.PkgPath.Pkg.Y)).files.get()
        assertEquals(
            listOf<Pair<String, String?>>(
                "/items" to """{"title":"t"}""",
                "/users?sort=name&fields=id&fields=name" to null,
                "/vendors/TESLA" to null,
                "/packages/x,y/files" to null,
            ),
            sent(),
        )
        val order = ok("[]").let { ordered -> ordered.items.get(order = Items.Get.Order.Asc) }
        assertIs<Items.Get.Response.Ok>(order)
        assertEquals("/items?order=asc", requests.last().url.encodedPathAndQuery)
    }
}
