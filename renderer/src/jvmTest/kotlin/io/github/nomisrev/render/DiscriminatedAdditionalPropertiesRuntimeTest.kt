package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.discriminated.additional.properties.Pet
import io.github.nomisrev.render.test.client.discriminated.additional.properties.PetsApi
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/discriminated-additional-properties` golden: the base `Pet` allows additional
 * properties, and so does every case (an `additional` JSON object), also those whose own schema declares none (`Cat`,
 * `Dog`) and the base's own case (`Default`). With the default `Json` the keys that are not properties land in
 * `additional` (not the tag), and encode back next to the tag, as the base and as the case on its own.
 */
class DiscriminatedAdditionalPropertiesRuntimeTest {
    private val pets = """
        [{"petType":"Pet","name":"Plain","age":3},{"petType":"cat","name":"Tom","huntingSkill":"lazy","indoor":true},{"petType":"dog","name":"Rex","packSize":2,"toys":["ball"]}]
    """.trimIndent()

    private val expected = listOf(
        Pet.Default(name = "Plain", additional = JsonObject(mapOf("age" to JsonPrimitive(3)))),
        Pet.Cat(name = "Tom", huntingSkill = "lazy", additional = JsonObject(mapOf("indoor" to JsonPrimitive(true)))),
        Pet.Dog(name = "Rex", packSize = 2, additional = JsonObject(mapOf("toys" to Json.parseToJsonElement("""["ball"]""")))),
    )

    private fun api(body: String) =
        PetsApi(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun unknownKeysOfEveryCaseAreAdditionalProperties() = runBlocking {
        assertEquals(expected, api(pets).pets.get())
    }

    @Test
    fun additionalPropertiesEncodeBackNextToTheTag() {
        assertEquals(pets, Json.encodeToString<List<Pet>>(expected))
    }

    @Test
    fun aCaseOnItsOwnKeepsItsAdditionalProperties() = runBlocking {
        val json = """{"petType":"cat","name":"Tom","indoor":true}"""
        val cat = Pet.Cat(name = "Tom", additional = JsonObject(mapOf("indoor" to JsonPrimitive(true))))
        assertEquals(cat, api(json).cats.id("1").get())
        assertEquals(cat, Json.decodeFromString<Pet.Cat>(json))
        assertEquals(json, Json.encodeToString(cat))
        assertEquals(json, Json.encodeToString<Pet>(cat))
    }

    @Test
    fun theTagOfTheBaseCaseIsNotAnAdditionalProperty() {
        val json = """{"petType":"Pet","name":"Plain"}"""
        assertEquals(Pet.Default(name = "Plain"), Json.decodeFromString<Pet>(json))
        assertEquals(json, Json.encodeToString<Pet>(Pet.Default(name = "Plain")))
    }
}
