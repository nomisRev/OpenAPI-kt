package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.decision.ambiguous.Api
import io.github.nomisrev.render.test.client.union.decision.ambiguous.Assigned
import io.github.nomisrev.render.test.client.union.decision.ambiguous.Circle
import io.github.nomisrev.render.test.client.union.decision.ambiguous.CircleOrRound
import io.github.nomisrev.render.test.client.union.decision.ambiguous.Detailed
import io.github.nomisrev.render.test.client.union.decision.ambiguous.DetailedOrPlain
import io.github.nomisrev.render.test.client.union.decision.ambiguous.Numbers
import io.github.nomisrev.render.test.client.union.decision.ambiguous.Plain
import io.github.nomisrev.render.test.client.union.decision.ambiguous.Texts
import io.github.nomisrev.render.test.client.union.decision.ambiguous.TextsOrNumbers
import io.github.nomisrev.render.test.client.union.decision.ambiguous.Unassigned
import io.github.nomisrev.render.test.client.union.decision.ambiguous.UnassignedOrAssigned
import io.github.nomisrev.render.test.client.union.decision.ambiguous.UnionSerializationException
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/union-decision-ambiguous` golden, with the default `Json` and Ktor's `json()`: a value
 * that several cases admit alike is read as one fixed case, which decodes it once, so that a malformed value is that
 * case's own error. Maps whose values differ are told apart by their first value.
 */
class UnionDecisionAmbiguousRuntimeTest {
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

    /** No case admits [json]: the error says so, with the whole value and what was [expected], and tried no case. */
    private inline fun <reified T> assertNoCase(json: String, expected: String) {
        val error = assertFailsWith<UnionSerializationException> { decode<T>(json) }
        val message = error.message.orEmpty()
        assertTrue(message.endsWith(": $expected"), "Expected '$expected' in: $message")
        assertEquals(Json.parseToJsonElement(json), error.payload)
        assertTrue(error.errors.isEmpty(), "Expected no case to be tried, but: ${error.errors}")
    }

    /** [json] is malformed for the case it selects: that case's own error, mentioning [text], not a union error. */
    private inline fun <reified T> assertCaseError(json: String, text: String) {
        val error = assertFailsWith<SerializationException> { decode<T>(json) }
        assertFalse(error is UnionSerializationException, "Expected the case's own error, but was: ${error.message}")
        assertTrue(text in error.message.orEmpty(), "Expected '$text' in: ${error.message}")
    }

    @Test
    fun identicalShapesAreTheFirstDeclaredCase(): Unit = runBlocking {
        assertEquals(CircleOrRound.CaseCircle(Circle(1)), api("{\"radius\":1}").circleOrRounds.get())
        assertDecodes<CircleOrRound>("{\"radius\":1}", CircleOrRound.CaseCircle(Circle(1)))
        assertCaseError<CircleOrRound>("{\"radius\":\"wide\"}", "wide")
        assertNoCase<CircleOrRound>("5", "expected an object")
    }

    /** `Detailed` is declared first, and reads an object without `detail` too: that one is `Plain`. */
    @Test
    fun anObjectWithoutTheOptionalPropertiesIsTheCaseWithoutThem(): Unit = runBlocking {
        assertEquals(DetailedOrPlain.CasePlain(Plain("m")), api("{\"message\":\"m\"}").detailedOrPlains.get())
        assertDecodes<DetailedOrPlain>("{\"message\":\"m\"}", DetailedOrPlain.CasePlain(Plain("m")))
        assertDecodes<DetailedOrPlain>("{\"message\":\"m\",\"detail\":\"d\"}", DetailedOrPlain.CaseDetailed(Detailed("m", "d")))
        assertCaseError<DetailedOrPlain>("{\"detail\":\"d\"}", "message")
    }

    /** `Unassigned` is declared first, and reads any `app`: only `null` is `Unassigned`. */
    @Test
    fun aValueThatIsNotNullIsTheCaseThatDoesNotAdmitNull(): Unit = runBlocking {
        val assigned = UnassignedOrAssigned.CaseAssigned(Assigned("a", "x"))
        assertEquals(assigned, api("{\"assignee\":\"a\",\"app\":\"x\"}").unassignedOrAssigneds.get())
        assertDecodes<UnassignedOrAssigned>("{\"assignee\":\"a\",\"app\":\"x\"}", assigned)
        assertDecodes<UnassignedOrAssigned>(
            "{\"assignee\":\"a\",\"app\":null}",
            UnassignedOrAssigned.CaseUnassigned(Unassigned("a", null)),
        )
        assertCaseError<UnassignedOrAssigned>("{\"assignee\":\"a\"}", "app")
    }

    /** Maps are told apart by their first value: no case is tried. */
    @Test
    fun mapsWhoseValuesDifferAreToldApartByTheFirstValue(): Unit = runBlocking {
        assertDecodes<TextsOrNumbers>("{\"a\":\"x\"}", TextsOrNumbers.CaseTexts(Texts(mapOf("a" to "x"))))
        assertDecodes<TextsOrNumbers>("{\"a\":1.5}", TextsOrNumbers.CaseNumbers(Numbers(mapOf("a" to 1.5))))
        assertNoCase<TextsOrNumbers>("{\"a\":true}", "expected the first value to be a string or a number")
        assertCaseError<TextsOrNumbers>("{\"a\":\"x\",\"b\":1}", "b")
    }
}
