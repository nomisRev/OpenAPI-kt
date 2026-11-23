package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.expanded.path.parameter.types.Accounts
import io.github.nomisrev.render.test.client.expanded.path.parameter.types.Api
import io.github.nomisrev.render.test.client.expanded.path.parameter.types.Format
import io.github.nomisrev.render.test.client.expanded.path.parameter.types.Modes
import io.github.nomisrev.render.test.client.expanded.path.parameter.types.Reports
import io.github.nomisrev.render.test.client.expanded.path.parameter.types.Shops
import io.github.nomisrev.render.test.client.expanded.path.parameter.types.Taken
import io.github.nomisrev.render.test.client.expanded.path.parameter.types.Users
import io.github.nomisrev.render.test.client.expanded.path.parameter.types.V1
import io.github.nomisrev.render.test.client.expanded.path.parameter.types.V2
import io.github.nomisrev.render.test.client.expanded.path.parameter.types.Verify
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/expanded-path-parameter-types` golden: the operation of every value of an enum path
 * parameter takes the one type the holder of the parameter declares, so one value is sent through two of the steps,
 * each of which requests its own path.
 */
class ExpandedPathParameterTypesRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()
    private val bodies = mutableListOf<String>()

    private val api = Api(
        HttpClient(
            MockEngine { request ->
                requests += request
                bodies += request.body.toByteArray().decodeToString()
                if (request.method == HttpMethod.Put) {
                    respond("""{"state":"used"}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                } else {
                    respond("", if (request.url.encodedPath in listOf("/json", "/xml")) HttpStatusCode.OK else HttpStatusCode.NoContent)
                }
            }
        ) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.com") }
        }
    )

    private val request: HttpRequestData
        get() = requests.last()

    @Test
    fun oneBodyThroughTheStepsOfTwoValues() = runBlocking {
        val body = V1.Service.Post.Body(a = "x")
        val requestType = V1.Service.Post.RequestType.Json

        api.v1.payments.post(body, requestType)
        api.v1.bulk.post(body, requestType)

        assertEquals(listOf(HttpMethod.Post, HttpMethod.Post), requests.map { it.method })
        assertEquals(listOf("/v1/payments", "/v1/bulk"), requests.map { it.url.encodedPath })
        assertEquals(listOf("""{"a":"x"}""", """{"a":"x"}"""), bodies)
        requests.forEach { assertEquals(ContentType.Application.Json, it.body.contentType?.withoutParameters()) }
    }

    @Test
    fun oneFormFieldThroughTheStepsOfTwoValues() = runBlocking {
        val type = Verify.Format.Post.Body.Type.B

        api.verify.json.post(type = type)
        api.verify.xml.post(type = type)

        assertEquals(listOf("/verify/json", "/verify/xml"), requests.map { it.url.encodedPath })
        assertEquals(listOf("type=b", "type=b"), bodies)
    }

    @Test
    fun oneFormFieldThroughTheStepsOfAParameterThatIsTheFirstSegment() = runBlocking {
        val type = Format.Post.Body.Type.Binary

        api.json.post(type = type)
        api.xml.post(type = type)

        assertEquals(listOf("/json", "/xml"), requests.map { it.url.encodedPath })
        assertEquals(listOf("type=binary", "type=binary"), bodies)
    }

    @Test
    fun oneBodyThroughAParameterInTheMiddleOfAPath() = runBlocking {
        val body = Shops.Kind.Items.IdPath.Put.Body(name = "n")
        val requestType = Shops.Kind.Items.IdPath.Put.RequestType.Json

        val retail: Shops.Kind.Items.IdPath.Put.Response = api.shops.retail.items.id("1").put(body, requestType)
        val wholesale: Shops.Kind.Items.IdPath.Put.Response = api.shops.wholesale.items.id("2").put(body, requestType)

        assertEquals(listOf("/shops/retail/items/1", "/shops/wholesale/items/2"), requests.map { it.url.encodedPath })
        assertEquals(listOf("""{"name":"n"}""", """{"name":"n"}"""), bodies)
        assertEquals(Shops.Kind.Items.IdPath.Put.Response.State.Used, retail.state)
        assertEquals(retail, wholesale)
    }

    @Test
    fun aHolderWhoseNameIsTaken() = runBlocking {
        val body = Taken.Service2.Post.Body(a = "x")

        api.taken.payments.post(body, Taken.Service2.Post.RequestType.Json)
        api.taken.bulk.post(body, Taken.Service2.Post.RequestType.Json)
        api.taken.service.get()

        assertEquals(listOf("/taken/payments", "/taken/bulk", "/taken/service"), requests.map { it.url.encodedPath })
        assertEquals(listOf("""{"a":"x"}""", """{"a":"x"}""", ""), bodies)

        val level = Modes.Mode2.Post.Body.Level.High
        api.modes.mode.post(level = level)
        api.modes.other.post(level = level)

        assertEquals(listOf("/modes/mode", "/modes/other"), requests.takeLast(2).map { it.url.encodedPath })
        assertEquals(listOf("level=high", "level=high"), bodies.takeLast(2))
    }

    @Test
    fun oneQueryParameterThroughTheStepsOfTwoValues() = runBlocking {
        val sort = Reports.Period.Get.Sort.Desc

        api.reports.daily.get(sort = sort)
        api.reports.weekly.get(sort = sort)

        assertEquals(
            listOf("https://example.com/reports/daily?sort=desc", "https://example.com/reports/weekly?sort=desc"),
            requests.map { it.url.toString() },
        )
    }

    @Test
    fun oneBodyThroughTheStepsOfTwoEnumParameters() = runBlocking {
        val body = V2.PaymentService.PaymentProduct.Post.Body(a = "x")
        val requestType = V2.PaymentService.PaymentProduct.Post.RequestType.Json

        api.v2.payments.sepa.post(body, requestType)
        api.v2.bulkPayments.target2.post(body, requestType)

        assertEquals(listOf("/v2/payments/sepa", "/v2/bulk-payments/target-2"), requests.map { it.url.encodedPath })
        assertEquals(listOf("""{"a":"x"}""", """{"a":"x"}"""), bodies)
    }

    @Test
    fun oneBodyThroughTheValuesOfAUnionParameter() = runBlocking {
        val body = Accounts.Id.Post.Body(a = "x")
        val requestType = Accounts.Id.Post.RequestType.Json

        api.accounts.me.post(body, requestType)
        api.accounts.all.post(body, requestType)
        api.accounts.id(7).post(body, requestType)

        assertEquals(listOf("/accounts/me", "/accounts/all", "/accounts/7"), requests.map { it.url.encodedPath })
        assertEquals(List(3) { """{"a":"x"}""" }, bodies)
    }

    @Test
    fun aParameterThatIsNotAnEnumDeclaresItsOwnTypes() = runBlocking {
        api.users.id("7").post(body = Users.IdPath.Post.Body(a = "x"), requestType = Users.IdPath.Post.RequestType.Json)

        assertEquals("/users/7", request.url.encodedPath)
        assertEquals("""{"a":"x"}""", bodies.last())
    }
}
