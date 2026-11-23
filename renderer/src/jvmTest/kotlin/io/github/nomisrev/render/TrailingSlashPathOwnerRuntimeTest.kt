package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.trailing.slash.path.owner.Api
import io.github.nomisrev.render.test.client.trailing.slash.path.owner.Company
import io.github.nomisrev.render.test.client.trailing.slash.path.owner.Creditors
import io.github.nomisrev.render.test.client.trailing.slash.path.owner.Orders
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/trailing-slash-path-owner` golden: an operation of a path that ends in a slash, and
 * one of the path `/`, takes the types its own class declares, and requests the path as it is written.
 */
class TrailingSlashPathOwnerRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()
    private val bodies = mutableListOf<String>()

    private val api = Api(
        HttpClient(
            MockEngine { request ->
                requests += request
                bodies += request.body.toByteArray().decodeToString()
                respond("", HttpStatusCode.NoContent)
            }
        ) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.com/") }
        }
    )

    private val request: HttpRequestData
        get() = requests.last()

    @Test
    fun aBodyWithTwoMediaTypesOfAPathThatEndsInASlash() = runBlocking {
        api.company.post(body = Company.Post.Body(a = "x"), requestType = Company.Post.RequestType.Json)

        assertEquals(HttpMethod.Post, request.method)
        assertEquals("https://example.com/company/", request.url.toString())
        assertEquals(ContentType.Application.Json, request.body.contentType?.withoutParameters())
        assertEquals("""{"a":"x"}""", bodies.last())
    }

    @Test
    fun aFormFieldOfAPathThatEndsInASlash() = runBlocking {
        api.creditors.post(kind = Creditors.Post.Body.Kind.B)

        assertEquals("https://example.com/creditors/", request.url.toString())
        assertEquals("kind=b", bodies.last())
    }

    @Test
    fun theSlashNextToTheSamePathWithoutIt() = runBlocking {
        api.orders.post(body = Orders.Post.Body(a = "x"), requestType = Orders.Post.RequestType.Json)

        assertEquals("https://example.com/orders", request.url.toString())
        assertEquals("""{"a":"x"}""", bodies.last())

        api.orders.slash.post(body = Orders.Slash.Post.Body(b = "y"), requestType = Orders.Slash.Post.RequestType.Json)

        assertEquals("https://example.com/orders/", request.url.toString())
        assertEquals("""{"b":"y"}""", bodies.last())
    }

    @Test
    fun aBodyWithTwoMediaTypesOfTheRootPath() = runBlocking {
        api.post(body = Api.Post.Body(a = "x"), requestType = Api.Post.RequestType.Json)

        assertEquals(HttpMethod.Post, request.method)
        assertEquals("https://example.com/", request.url.toString())
        assertEquals(ContentType.Application.Json, request.body.contentType?.withoutParameters())
        assertEquals("""{"a":"x"}""", bodies.last())
    }
}
