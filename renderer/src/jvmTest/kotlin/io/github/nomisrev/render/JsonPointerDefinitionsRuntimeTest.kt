package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.json.pointer.definitions.Api
import io.github.nomisrev.render.test.client.json.pointer.definitions.Country
import io.github.nomisrev.render.test.client.json.pointer.definitions.Customer
import io.github.nomisrev.render.test.client.json.pointer.definitions.Order
import io.github.nomisrev.render.test.client.json.pointer.definitions.Shop
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Runtime check for the `client/json-pointer-definitions` golden: a schema under `definitions` or `$defs` is one
 * class of the schema that holds it (`Customer.Address`, `Customer.Role`), which every reference to it uses, so one
 * value goes through the schema that holds it, another schema, a request body and a response.
 */
class JsonPointerDefinitionsRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun api(response: String) =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond(response, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private val address = Customer.Address("Gent", Customer.Address.Geo(51.05), Country("BE"))
    private val addressJson = """{"city":"Gent","geo":{"lat":51.05},"country":{"code":"BE"}}"""

    @Test
    fun theSchemaThatHoldsTheDefinitionsDecodesThem(): Unit = runBlocking {
        val customer = api("""{"id":7,"home":$addressJson,"role":"admin"}""").customers.id("c1").get()
        assertEquals(Customer(7L, address, Customer.Role.Admin), customer)
        assertEquals("/customers/c1", requests.single().url.encodedPath)
    }

    @Test
    fun anotherSchemaDecodesTheSameTypes(): Unit = runBlocking {
        val order = api("""{"buyer":7,"shipTo":$addressJson,"geo":{"lat":51.05},"role":"member"}""").orders.id("o1").get()
        assertEquals(Order(7L, address, Customer.Address.Geo(51.05), Customer.Role.Member), order)
        // The address of an order is the address of a customer: one type.
        assertEquals(address, Customer(id = 1L, home = order.shipTo).home)
    }

    @Test
    fun theDefinitionIsSentAsTheBodyAndReadFromTheResponse(): Unit = runBlocking {
        val response: Customer.Address = api(addressJson).addresses.post(address)
        val body = assertIs<TextContent>(requests.single().body)
        assertEquals(ContentType.Application.Json, body.contentType.withoutParameters())
        assertEquals(addressJson, body.text)
        assertEquals(address, response)
    }

    @Test
    fun aNumberedDefinitionIsItsOwnClass(): Unit = runBlocking {
        val shop = api("""{"address":{"street":"Meir"},"billing":{"city":"Antwerp"}}""").shops.id("s1").get()
        assertEquals(Shop(Shop.Address("Meir"), Shop.Address2("Antwerp")), shop)
    }
}
