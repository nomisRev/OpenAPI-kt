package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.allof.siblings.Address
import io.github.nomisrev.render.test.client.allof.siblings.Api
import io.github.nomisrev.render.test.client.allof.siblings.CreateWarehouseRequestBody
import io.github.nomisrev.render.test.client.allof.siblings.User
import io.github.nomisrev.render.test.client.allof.siblings.UserProfile
import io.github.nomisrev.render.test.client.allof.siblings.Warehouse
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The properties and `required` next to `allOf` are on the wire: a `User` response decodes the base's and its own
 * properties, the request body `allOf: [warehouse]` with `required` next to it sends the properties it requires, and a
 * value without a property required next to `allOf` does not decode. Uses the generated goldens under
 * `kotlinTestData/client/allof-siblings` directly, with the default `Json`.
 */
class AllOfSiblingsRoundTripTest {
    private val json = Json

    private fun api(response: String, sent: MutableList<String> = mutableListOf()): Api =
        Api(HttpClient(MockEngine { request ->
            (request.body as? OutgoingContent.ByteArrayContent)?.let { sent += it.bytes().decodeToString() }
            respond(response, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun aUserResponseHasTheBasesAndItsOwnProperties() = runBlocking {
        val response = """
            {
              "objectId": "1",
              "objectType": "User",
              "accountEnabled": true,
              "displayName": "Ada",
              "manager": { "objectType": "User", "level": 2 }
            }
        """.trimIndent()
        val user = api(response).users.id("1").get()
        assertEquals(
            User(
                objectId = "1",
                objectType = "User",
                accountEnabled = true,
                displayName = "Ada",
                manager = User.Manager(objectType = "User", level = 2),
            ),
            user
        )
        assertEquals(json.parseToJsonElement(response), json.parseToJsonElement(json.encodeToString(user)))
    }

    @Test
    fun aProfileHasThePropertiesOfEveryMemberAndNextToThem() = runBlocking {
        val profile = api("""{ "objectType": "User", "nickname": "ada", "bio": "Mathematician" }""").profile.get()
        assertEquals(UserProfile(objectType = "User", nickname = "ada", bio = "Mathematician"), profile)
    }

    @Test
    fun theRequestBodySendsThePropertiesRequiredNextToAllOf() = runBlocking {
        val sent = mutableListOf<String>()
        val created = api("""{ "warehouse_id": "w1", "name": "Main" }""", sent).warehouses.post(
            CreateWarehouseRequestBody(name = "Main", originAddress = Address(city = "Ghent"))
        )
        assertEquals(Warehouse(warehouseId = "w1", name = "Main"), created)
        assertEquals(
            json.parseToJsonElement("""{ "name": "Main", "origin_address": { "city": "Ghent" } }"""),
            json.parseToJsonElement(sent.single())
        )
    }

    @Test
    fun aValueWithoutAPropertyRequiredNextToAllOfDoesNotDecode() {
        assertFailsWith<SerializationException> {
            json.decodeFromString<User>("""{ "objectType": "User" }""")
        }
        assertFailsWith<SerializationException> {
            json.decodeFromString<CreateWarehouseRequestBody>("""{ "name": "Main" }""")
        }
        assertFailsWith<SerializationException> {
            json.decodeFromString<UserProfile>("""{ "objectType": "User" }""")
        }
    }
}
