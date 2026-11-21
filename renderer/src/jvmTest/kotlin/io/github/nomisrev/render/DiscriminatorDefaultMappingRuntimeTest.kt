package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.discriminator.default.mapping.Api
import io.github.nomisrev.render.test.client.discriminator.default.mapping.Pet
import io.github.nomisrev.render.test.client.discriminator.default.mapping.Shape
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/discriminator-default-mapping` golden, with the default `Json` and Ktor's `json()`:
 * a tag that no mapping selects, and an object without the tag, is the default case of OpenAPI 3.2 `defaultMapping`
 * (`issues/discriminator-default-mapping-oas32.md`), which keeps the tag it was read with. Before, both were refused.
 */
class DiscriminatorDefaultMappingRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    /** [json] decodes as [expected], and [expected] encodes back to [json]. */
    private inline fun <reified T> assertDecodes(json: String, expected: T) {
        val serializer: KSerializer<T> = serializer()
        assertEquals(expected, Json.decodeFromString(serializer, json))
        assertEquals(Json.parseToJsonElement(json), Json.parseToJsonElement(Json.encodeToString(serializer, expected)))
    }

    /** `Cat` has no `petType`: its serializer reads and writes the tag. */
    @Test
    fun aMappedTagSelectsItsCaseWhichWritesTheTagBack(): Unit = runBlocking {
        assertEquals(Pet.Cat(meows = true), api("{\"petType\":\"cat\",\"meows\":true}").pets.get())
        assertDecodes<Pet>("{\"petType\":\"cat\",\"meows\":true}", Pet.Cat(meows = true))
        assertDecodes<Pet>("{\"petType\":\"dog\",\"barks\":false}", Pet.Dog(barks = false))
    }

    @Test
    fun aTagNoMappingSelectsIsTheDefaultCaseWithThatTag(): Unit = runBlocking {
        assertEquals(
            Pet.OtherPet(petType = "bird", name = "tweety"),
            api("{\"petType\":\"bird\",\"name\":\"tweety\"}").pets.get(),
        )
        assertDecodes<Pet>("{\"petType\":\"bird\",\"name\":\"tweety\"}", Pet.OtherPet(petType = "bird", name = "tweety"))
    }

    @Test
    fun anObjectWithoutTheTagIsTheDefaultCase(): Unit = runBlocking {
        assertEquals(Pet.OtherPet(name = "tweety"), api("{\"name\":\"tweety\"}").pets.get())
        assertDecodes<Pet>("{\"name\":\"tweety\"}", Pet.OtherPet(name = "tweety"))
    }

    /** The default is named by `defaultMapping` only: it is a case all the same, with a property for the tag. */
    @Test
    fun aDefaultThatIsNoBranchIsACaseToo(): Unit = runBlocking {
        assertEquals(Shape.Circle(radius = 1.5), api("{\"kind\":\"circle\",\"radius\":1.5}").shapes.get())
        assertDecodes<Shape>("{\"kind\":\"square\",\"label\":\"s\"}", Shape.Unknown(label = "s", kind = "square"))
        assertDecodes<Shape>("{\"label\":\"s\"}", Shape.Unknown(label = "s"))
    }
}
