package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.anyof.combined.Account
import io.github.nomisrev.render.test.client.anyof.combined.Api
import io.github.nomisrev.render.test.client.anyof.combined.Measure
import io.github.nomisrev.render.test.client.anyof.combined.Payment
import io.github.nomisrev.render.test.client.anyof.combined.Pet
import io.github.nomisrev.render.test.client.anyof.combined.Source
import io.github.nomisrev.render.test.client.anyof.combined.SourceOrToken
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/anyof-combined` golden, with the default `Json` and Ktor's `json()`: a value that
 * validates against two branches of an `anyOf` is read whole and written back as it was
 * (`issues/anyof-of-objects-read-as-oneof.md`). Before, it was refused for an unknown key, or lost the
 * properties of the second branch where unknown keys are ignored.
 */
class AnyOfCombinedRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private inline fun <reified T> decode(json: String): T = Json.decodeFromString(serializer<T>(), json)

    /** [json] decodes as [expected], and [expected] encodes back to [json]. */
    private inline fun <reified T> assertDecodes(json: String, expected: T) {
        val serializer: KSerializer<T> = serializer()
        assertEquals(expected, Json.decodeFromString(serializer, json))
        assertEquals(Json.parseToJsonElement(json), Json.parseToJsonElement(Json.encodeToString(serializer, expected)))
    }

    @Test
    fun aValueOfBothBranchesIsReadWhole(): Unit = runBlocking {
        assertEquals(
            Source(number = "4242", iban = "BE68"),
            api("{\"number\":\"4242\",\"iban\":\"BE68\"}").sources.get(),
        )
        assertDecodes<Source>("{\"number\":\"4242\",\"iban\":\"BE68\"}", Source(number = "4242", iban = "BE68"))
    }

    @Test
    fun aValueOfOneBranchIsReadToo(): Unit = runBlocking {
        assertDecodes<Source>("{\"number\":\"4242\"}", Source(number = "4242"))
        assertDecodes<Source>("{\"iban\":\"BE68\"}", Source(iban = "BE68"))
    }

    /** `id` is required by both branches, so by the object. */
    @Test
    fun aPropertyEveryBranchRequiresIsRequired(): Unit = runBlocking {
        assertEquals(Account(id = "1", iban = "BE68"), api("{\"id\":\"1\",\"iban\":\"BE68\"}").accounts.get())
        val error = assertFailsWith<SerializationException> { decode<Account>("{\"iban\":\"BE68\"}") }
        assertTrue("id" in error.message.orEmpty(), error.message)
    }

    @Test
    fun referencedBranchesAreOneObjectToo(): Unit = runBlocking {
        assertEquals(Payment(number = "4242", iban = "BE68"), api("{\"number\":\"4242\",\"iban\":\"BE68\"}").payments.get())
    }

    /** No value is a cat and a dog: the tag tells them apart, as for a `oneOf`. */
    @Test
    fun branchesThatExcludeEachOtherAreAUnion(): Unit = runBlocking {
        assertEquals(Pet.Cat(meows = true), api("{\"kind\":\"cat\",\"meows\":true}").pets.get())
        assertDecodes<Pet>("{\"kind\":\"dog\",\"barks\":true}", Pet.Dog(barks = true))
    }

    @Test
    fun aStringNextToTheObjects(): Unit = runBlocking {
        assertEquals(SourceOrToken.CaseString("tok"), api("\"tok\"").sourceOrTokens.get())
        assertDecodes<SourceOrToken>(
            "{\"number\":\"4242\",\"iban\":\"BE68\"}",
            SourceOrToken.NumberAndIban(number = "4242", iban = "BE68"),
        )
    }

    /** `value` is a string in one branch and a number in the other. */
    @Test
    fun aPropertyTheBranchesDeclareDifferentlyIsEither(): Unit = runBlocking {
        assertEquals(
            Measure(value = Measure.Value.CaseString("1 m"), unit = "m"),
            api("{\"value\":\"1 m\",\"unit\":\"m\"}").measures.get(),
        )
        assertDecodes<Measure>("{\"value\":1.5,\"scale\":2}", Measure(value = Measure.Value.CaseDouble(1.5), scale = 2))
    }
}
