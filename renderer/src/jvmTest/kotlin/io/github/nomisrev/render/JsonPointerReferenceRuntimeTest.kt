package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.json.pointer.reference.Api
import io.github.nomisrev.render.test.client.json.pointer.reference.Order
import io.github.nomisrev.render.test.client.json.pointer.reference.Orders
import io.github.nomisrev.render.test.client.json.pointer.reference.User
import io.github.nomisrev.render.test.client.json.pointer.reference.Users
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
 * Runtime check for the `client/json-pointer-reference` golden: the types `User` declares inside (`User.Address`,
 * `User.Role`, `User.Tags`) are the types of everything that refers to them by a JSON Pointer, so one value goes
 * through a request body, a response and a second schema; a parameter and a response that are reused from another
 * operation are sent and read like the ones written there.
 */
class JsonPointerReferenceRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun api(response: String, status: HttpStatusCode = HttpStatusCode.OK) =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond(response, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun sent(): String {
        val body = assertIs<TextContent>(requests.single().body)
        assertEquals(ContentType.Application.Json, body.contentType.withoutParameters())
        return body.text
    }

    @Test
    fun theSharedTypeIsSentAsTheBodyAndReadFromTheResponse(): Unit = runBlocking {
        val address = User.Address(city = "Antwerp", street = "Meir")
        val response = api("""{"city":"Antwerp","street":"Meir"}""").orders.post(address)
        assertEquals("""{"city":"Antwerp","street":"Meir"}""", sent())
        // The value that was sent is the value that is read: one type.
        assertEquals<Any?>(Orders.Post.Response.Ok(address), response)
    }

    @Test
    fun theReusedParameterAndTheParameterOfTheSharedEnumAreSent(): Unit = runBlocking {
        api("""{"city":"Gent"}""").orders.post(User.Address("Gent"), verbose = true, role = User.Role.Admin)
        val parameters = requests.single().url.parameters
        assertEquals("true", parameters["verbose"])
        assertEquals("admin", parameters["role"])
        assertEquals("/orders", requests.single().url.encodedPath)
    }

    @Test
    fun theReusedResponseIsReadLikeTheOneItPointsTo(): Unit = runBlocking {
        val unauthorized = """{"message":"no"}"""
        val orders = api(unauthorized, HttpStatusCode.Unauthorized).orders.post(User.Address("Gent"))
        assertEquals<Any?>(Orders.Post.Response.Unauthorized("no"), orders)
        val users = api(unauthorized, HttpStatusCode.Unauthorized).users.id(7).get(verbose = false)
        assertEquals<Any?>(Users.IdPath.Get.Response.Unauthorized("no"), users)
        assertEquals("false", requests.last().url.parameters["verbose"])
    }

    @Test
    fun aSecondSchemaHoldsTheTypesOfTheFirst(): Unit = runBlocking {
        val order = api(
            """{"buyer":7,"shipping":{"city":"Gent"},"role":"member","tags":[{"label":"a"}],"firstTag":{"label":"a"}}"""
        ).orders.id("o1").get()
        val tag = User.Tags("a")
        assertEquals(Order(7L, User.Address("Gent"), User.Role.Member, listOf(tag), tag), order)
        assertEquals("/orders/o1", requests.single().url.encodedPath)
    }

    @Test
    fun aPathParameterThatPointsToAPrimitiveIsThatPrimitive(): Unit = runBlocking {
        val response = api("""{"id":7,"address":{"city":"Gent"},"role":"admin"}""").users.id(7L).get()
        assertEquals("/users/7", requests.single().url.encodedPath)
        val user = assertIs<Users.IdPath.Get.Response.Ok>(response).value
        // `Order.shipping` takes the address of a user as it is.
        assertEquals(User.Address("Gent"), Order(buyer = user.id, shipping = user.address).shipping)
    }
}
