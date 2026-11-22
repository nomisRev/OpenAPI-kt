package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.decision.pointer.reference.Api
import io.github.nomisrev.render.test.client.union.decision.pointer.reference.Customer
import io.github.nomisrev.render.test.client.union.decision.pointer.reference.Pick
import io.github.nomisrev.render.test.client.union.decision.pointer.reference.Projects
import io.github.nomisrev.render.test.client.union.decision.pointer.reference.UnionSerializationException
import io.github.nomisrev.render.test.client.union.decision.pointer.reference.User
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.JsonConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/union-decision-pointer-reference` golden: a union whose cases are references that are
 * JSON Pointers reads a value of each case, and refuses a value of none with its own error. Such a case was the
 * fallback: the value was read as that case, and the error was the one of its class.
 */
class UnionDecisionPointerReferenceRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    /** The union refuses the value: no case was selected for it, so the error is not the one of a case. */
    private fun assertRefused(read: suspend () -> Any?) {
        val error = assertFailsWith<JsonConvertException> { runBlocking { read() } }
        val causes = generateSequence<Throwable>(error) { it.cause }.toList()
        assertTrue(causes.any { it is UnionSerializationException }, "Expected the error of the union, but was: $causes")
    }

    @Test
    fun casesInAComponentADefinitionAndAResponseAreToldApart(): Unit = runBlocking {
        assertEquals<Any?>(
            Pick.Apart.Get.Response.CaseAddress(User.Address("s", "z")),
            api("""{"street":"s","zip":"z"}""").pick.apart.get(),
        )
        assertEquals<Any?>(Pick.Apart.Get.Response.CaseCity(Customer.City("c")), api("""{"city":"c"}""").pick.apart.get())
        assertEquals<Any?>(
            Pick.Apart.Get.Response.CaseResponse(Projects.Get.Response("t")),
            api("""{"title":"t"}""").pick.apart.get(),
        )
    }

    @Test
    fun aValueOfNoCaseIsRefusedByTheUnion() {
        assertRefused { api("""{"zzz":1}""").pick.apart.get() }
        assertRefused { api("{}").pick.apart.get() }
        assertRefused { api("5").pick.apart.get() }
    }

    @Test
    fun aCaseWhosePropertiesAreAllOptionalReadsTheObjectsNoOtherCaseReads(): Unit = runBlocking {
        assertEquals<Any?>(Pick.Optional.Get.Response.CasePrefs(User.Prefs("t")), api("""{"theme":"t"}""").pick.optional.get())
        assertEquals<Any?>(Pick.Optional.Get.Response.CasePrefs(User.Prefs()), api("{}").pick.optional.get())
        assertEquals<Any?>(Pick.Optional.Get.Response.CaseElse("x"), api("""{"other":"x"}""").pick.optional.get())
        assertRefused { api("5").pick.optional.get() }
    }

    @Test
    fun theKindOfTheValueSelectsTheCase(): Unit = runBlocking {
        assertEquals<Any?>(Pick.Kinds.Get.Response.CaseAddress(User.Address("s")), api("""{"street":"s"}""").pick.kinds.get())
        assertEquals<Any?>(Pick.Kinds.Get.Response.CaseStatus(User.Status.On), api("\"on\"").pick.kinds.get())
        assertEquals<Any?>(Pick.Kinds.Get.Response.CaseLong(3), api("3").pick.kinds.get())
        assertRefused { api("true").pick.kinds.get() }
    }

    @Test
    fun theTagOfTheValueSelectsTheCase(): Unit = runBlocking {
        assertEquals<Any?>(
            Pick.Tags.Get.Response.CaseCat(User.Cat(User.Cat.Type.Cat, "c")),
            api("""{"type":"cat","name":"c"}""").pick.tags.get(),
        )
        assertEquals<Any?>(Pick.Tags.Get.Response.CaseDog(User.Dog(User.Dog.Type.Dog)), api("""{"type":"dog"}""").pick.tags.get())
        assertEquals<Any?>(Pick.Tags.Get.Response.CaseString("s"), api("\"s\"").pick.tags.get())
        assertRefused { api("""{"type":"bird"}""").pick.tags.get() }
    }
}
