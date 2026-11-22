package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.decision.asked.Api
import io.github.nomisrev.render.test.client.union.decision.asked.Asked
import io.github.nomisrev.render.test.client.union.decision.asked.Bag
import io.github.nomisrev.render.test.client.union.decision.asked.Cause
import io.github.nomisrev.render.test.client.union.decision.asked.Chain
import io.github.nomisrev.render.test.client.union.decision.asked.Color
import io.github.nomisrev.render.test.client.union.decision.asked.Colors
import io.github.nomisrev.render.test.client.union.decision.asked.Count
import io.github.nomisrev.render.test.client.union.decision.asked.CountBag
import io.github.nomisrev.render.test.client.union.decision.asked.Deep
import io.github.nomisrev.render.test.client.union.decision.asked.Detailed
import io.github.nomisrev.render.test.client.union.decision.asked.Digits
import io.github.nomisrev.render.test.client.union.decision.asked.Draft
import io.github.nomisrev.render.test.client.union.decision.asked.Event
import io.github.nomisrev.render.test.client.union.decision.asked.Final
import io.github.nomisrev.render.test.client.union.decision.asked.Labeled
import io.github.nomisrev.render.test.client.union.decision.asked.Lists
import io.github.nomisrev.render.test.client.union.decision.asked.Names
import io.github.nomisrev.render.test.client.union.decision.asked.Precision
import io.github.nomisrev.render.test.client.union.decision.asked.Problem
import io.github.nomisrev.render.test.client.union.decision.asked.Reading
import io.github.nomisrev.render.test.client.union.decision.asked.Rows
import io.github.nomisrev.render.test.client.union.decision.asked.Simple
import io.github.nomisrev.render.test.client.union.decision.asked.Stage
import io.github.nomisrev.render.test.client.union.decision.asked.Stamp
import io.github.nomisrev.render.test.client.union.decision.asked.Text
import io.github.nomisrev.render.test.client.union.decision.asked.TextBag
import io.github.nomisrev.render.test.client.union.decision.asked.Timed
import io.github.nomisrev.render.test.client.union.decision.asked.Trouble
import io.github.nomisrev.render.test.client.union.decision.asked.UnionCaseFailure
import io.github.nomisrev.render.test.client.union.decision.asked.UnionSerializationException
import io.github.nomisrev.render.test.client.union.decision.asked.Words
import io.github.nomisrev.render.test.client.union.decision.asked.admitsAsked
import io.github.nomisrev.render.test.client.union.decision.asked.admitsBag
import io.github.nomisrev.render.test.client.union.decision.asked.admitsChain
import io.github.nomisrev.render.test.client.union.decision.asked.admitsDeep
import io.github.nomisrev.render.test.client.union.decision.asked.admitsEvent
import io.github.nomisrev.render.test.client.union.decision.asked.admitsLists
import io.github.nomisrev.render.test.client.union.decision.asked.admitsPrecision
import io.github.nomisrev.render.test.client.union.decision.asked.admitsProblem
import io.github.nomisrev.render.test.client.union.decision.asked.admitsReading
import io.github.nomisrev.render.test.client.union.decision.asked.admitsRows
import io.github.nomisrev.render.test.client.union.decision.asked.admitsStage
import io.github.nomisrev.render.test.client.union.decision.asked.admitsStamp
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.MissingFieldException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Runtime check for the `client/union-decision-asked` golden (slice 2 of
 * `issues/design-union-admits-predicates.md`), with the default `Json` and Ktor's `json()`: where the decision does not
 * tell the cases apart, or selects one from a part of the value, the union reads a value as the case that admits the
 * whole of it. A value several cases admit is the one the decision selects, as before; a value none admits is the
 * selected case's own error, or a [UnionSerializationException] where the decision selects none. And the check of
 * each of these unions accepts exactly what its serializer reads.
 */
@OptIn(ExperimentalUuidApi::class, ExperimentalSerializationApi::class)
class UnionDecisionAskedRuntimeTest {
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

    /** No case admits [json], and the decision selects none: the error says which cases were asked. */
    private inline fun <reified T> assertNoCase(json: String, expected: String) {
        val error = assertFailsWith<UnionSerializationException> { decode<T>(json) }
        assertTrue(error.message.orEmpty().endsWith(": $expected"), "Expected '$expected' in: ${error.message}")
    }

    /** No case admits [json]: the error is the selected case's own, mentioning [text]. */
    private inline fun <reified T> assertCaseError(json: String, text: String) {
        val error = assertFailsWith<SerializationException> { decode<T>(json) }
        assertFalse(error is UnionSerializationException, "Expected the case's own error, but was: ${error.message}")
        assertTrue(text in error.message.orEmpty(), "Expected '$text' in: ${error.message}")
    }

    /** R1: `c` is only a `Final`. It was read as `Draft`, the selected of two cases taken to admit the same values. */
    @Test
    fun aValueOnlyOneOfTheCasesAdmitsIsThatCase(): Unit = runBlocking {
        assertEquals(Stage.CaseFinal(Final(Final.Status.C)), api("""{"status":"c"}""").stages.get())
        assertDecodes<Stage>("""{"status":"c"}""", Stage.CaseFinal(Final(Final.Status.C)))
        assertDecodes<Stage>("""{"status":"a"}""", Stage.CaseDraft(Draft(Draft.Status.A)))
        // Both admit it: the selected case, as before, with its warning.
        assertDecodes<Stage>("""{"status":"b"}""", Stage.CaseDraft(Draft(Draft.Status.B)))
        assertDecodes<Stage>("{}", Stage.CaseDraft(Draft()))
        // None admits it: the selected case's own error.
        assertCaseError<Stage>("""{"status":"z"}""", "z")
    }

    /** The union and the case a failing value was read as, from the exceptions suppressed in [error] and its causes. */
    private fun readAs(error: Throwable): List<Pair<String, String>> =
        generateSequence(error) { it.cause }
            .flatMap { it.suppressedExceptions }
            .filterIsInstance<UnionCaseFailure>()
            .map { it.union to it.case }
            .toList()

    /**
     * A failure inside the selected case is the error of the case's serializer itself, with its type and its message:
     * which union read the value as which case is an exception suppressed in it, so a stack trace shows it.
     */
    @Test
    fun aFailureInsideTheSelectedCaseIsTheCasesOwnErrorAndSaysTheUnionAndTheCase(): Unit = runBlocking {
        val own = assertFailsWith<SerializationException> {
            Json.decodeFromJsonElement(Draft.serializer(), Json.parseToJsonElement("""{"status":"z"}"""))
        }
        val error = assertFailsWith<SerializationException> { decode<Stage>("""{"status":"z"}""") }
        assertEquals(own::class, error::class)
        assertEquals(own.message, error.message)
        assertNull(error.cause)
        assertEquals(listOf("Stage" to "CaseDraft"), readAs(error))
        assertTrue("Stage was read as its case CaseDraft" in error.stackTraceToString(), error.stackTraceToString())
        // Through a union that is a property of an object: the same error, which says the union.
        val nested = assertFailsWith<SerializationException> { decode<Asked>("""{"stage":{"status":"z"}}""") }
        assertEquals(own::class, nested::class)
        assertEquals(listOf("Stage" to "CaseDraft"), readAs(nested))
        // A missing field stays a `MissingFieldException`, to which the enclosing decoder adds the path of the value.
        val missing = assertFailsWith<MissingFieldException> { decode<Asked>("""{"chain":{"word":"w"}}""") }
        assertTrue("name" in missing.missingFields && "\$.chain" in missing.message.orEmpty(), missing.message)
        assertTrue(readAs(missing).isNotEmpty(), missing.stackTraceToString())
    }

    /** R4: an empty `errors` tells nothing: `note` does. It was read as `Simple`, which then refused the number. */
    @Test
    fun aPartThatTheCasesReadAlikeDoesNotDecideTheWholeValue(): Unit = runBlocking {
        val detailed = Problem.CaseDetailed(Detailed(emptyList(), note = 5))
        assertDecodes<Problem>("""{"errors":[],"note":5}""", detailed)
        // Ktor's `json()` is lenient, and a lenient string reads a number: both cases admit it there. It is written as
        // a number, so it is the case that reads a number.
        assertEquals(detailed, api("""{"errors":[],"note":5}""").problems.get())
        // A boolean is written as neither: the case that reads it at all, which is the lenient string.
        assertEquals(Problem.CaseSimple(Simple(emptyList(), note = "true")), api("""{"errors":[],"note":true}""").problems.get())
        assertEquals(Problem.CaseSimple(Simple(emptyList(), note = "n")), api("""{"errors":[],"note":"n"}""").problems.get())
        assertDecodes<Problem>("""{"errors":[],"note":"n"}""", Problem.CaseSimple(Simple(emptyList(), note = "n")))
        // Both admit it: the first declared.
        assertDecodes<Problem>("""{"errors":[]}""", Problem.CaseSimple(Simple(emptyList())))
        // The first element decides, as before.
        assertDecodes<Problem>("""{"errors":["e"]}""", Problem.CaseSimple(Simple(listOf("e"))))
        assertDecodes<Problem>("""{"errors":[{"code":"c"}]}""", Problem.CaseDetailed(Detailed(listOf(Cause("c")))))
        assertCaseError<Problem>("""{"errors":[],"note":true}""", "note")
    }

    /** A value both cases read is the case it is written as, whatever the order the cases are declared in. */
    @Test
    fun aValueTwoCasesReadIsTheCaseItIsWrittenAs(): Unit = runBlocking {
        // An integer reads a quoted number with every `Json`, and `Detailed` is asked first here.
        assertDecodes<Trouble>("""{"errors":[],"note":"5"}""", Trouble.CaseSimple(Simple(emptyList(), note = "5")))
        assertDecodes<Trouble>("""{"errors":[],"note":5}""", Trouble.CaseDetailed(Detailed(emptyList(), note = 5)))
        assertDecodes<Problem>("""{"errors":[],"note":"5"}""", Problem.CaseSimple(Simple(emptyList(), note = "5")))
        assertEquals(Trouble.CaseDetailed(Detailed(emptyList(), note = 5)), api("""{"errors":[],"note":5}""").troubles.get())
        assertEquals(Trouble.CaseSimple(Simple(emptyList(), note = "5")), api("""{"errors":[],"note":"5"}""").troubles.get())
        // Written as neither: the first case that reads it at all.
        assertDecodes<Trouble>("""{"errors":[]}""", Trouble.CaseDetailed(Detailed(emptyList())))
        assertCaseError<Trouble>("""{"errors":[],"note":true}""", "note")
    }

    /** `null` in `p` tells nothing: `q` does, and the other way around. */
    @Test
    fun nullInOnePropertyLeavesTheOtherToDecide(): Unit = runBlocking {
        assertEquals(Reading.CaseText(Text(null, "x")), api("""{"p":null,"q":"x"}""").readings.get())
        // With the lenient `json()` of Ktor a string reads `5`, so `Text` admits it too: it is written as a number.
        assertEquals(Reading.CaseCount(Count(null, 5)), api("""{"p":null,"q":5}""").readings.get())
        assertDecodes<Reading>("""{"p":null,"q":5}""", Reading.CaseCount(Count(null, 5)))
        assertDecodes<Reading>("""{"p":null,"q":"x"}""", Reading.CaseText(Text(null, "x")))
        assertDecodes<Reading>("""{"p":1,"q":null}""", Reading.CaseCount(Count(1, null)))
        assertDecodes<Reading>("""{"p":null,"q":null}""", Reading.CaseText(Text(null, null)))
        assertNoCase<Reading>("""{"p":"x","q":5}""", "expected a value that one of [CaseText, CaseCount] admits")
    }

    /** R5: what was tried in turn is asked. Every element of every row, a reference to an array, a format in a property. */
    @Test
    fun theShapesThatWereTriedInTurnAreAsked(): Unit = runBlocking {
        assertEquals(Rows.CaseStringsList(listOf(listOf("red", "blue"))), api("""[["red","blue"]]""").rowss.get())
        assertDecodes<Rows>("""[["red"],["green"]]""", Rows.CaseColorListList(listOf(listOf(Color.Red), listOf(Color.Green))))
        assertDecodes<Rows>("""[["red"],["blue"]]""", Rows.CaseStringsList(listOf(listOf("red"), listOf("blue"))))
        assertDecodes<Rows>("[]", Rows.CaseColorListList(emptyList()))
        assertNoCase<Rows>("""[["red",1]]""", "expected a value that one of [CaseColorListList, CaseStringsList] admits")

        assertDecodes<Lists>("""["red","green"]""", Lists.CaseColors(Colors(listOf(Color.Red, Color.Green))))
        assertDecodes<Lists>("""["red","blue"]""", Lists.CaseNames(Names(listOf("red", "blue"))))

        val moment = "2024-01-02T03:04:05Z"
        assertDecodes<Event>("""{"at":"$moment"}""", Event.CaseTimed(Timed(Instant.parse(moment))))
        assertDecodes<Event>("""{"at":"later"}""", Event.CaseLabeled(Labeled("later")))
    }

    /** Cases that differ through a reference to themselves, or deeper than the analysis looks, or by the values of a map. */
    @Test
    fun whereTheAnalysisStopsTheCasesAreAsked(): Unit = runBlocking {
        assertEquals(
            Chain.CaseDigits(Digits("a", next = Digits("b", digit = 1))),
            api("""{"name":"a","next":{"name":"b","digit":1}}""").chains.get(),
        )
        assertDecodes<Chain>("""{"name":"a","next":{"name":"b","word":"w"}}""", Chain.CaseWords(Words("a", next = Words("b", word = "w"))))
        assertDecodes<Chain>("""{"name":"a"}""", Chain.CaseWords(Words("a")))

        val a = """{"p":{"p":{"p":{"p":{"a":"x"}}}}}"""
        val b = """{"p":{"p":{"p":{"p":{"b":"x"}}}}}"""
        assertTrue(decode<Deep>(a) is Deep.CaseDeepA)
        assertTrue(decode<Deep>(b) is Deep.CaseDeepB)
        assertEquals(Json.parseToJsonElement(b), Json.encodeToJsonElement(Deep.serializer(), decode<Deep>(b)))

        assertDecodes<Bag>("""{"name":"n","k":"v"}""", Bag.CaseTextBag(TextBag("n", mapOf("k" to "v"))))
        assertDecodes<Bag>("""{"name":"n","k":1}""", Bag.CaseCountBag(CountBag("n", mapOf("k" to 1))))
        assertDecodes<Bag>("""{"name":"n"}""", Bag.CaseTextBag(TextBag("n")))
    }

    /** A format is told from any string by the parser of its type, not by decoding the case in a `try`. */
    @Test
    fun aFormatIsToldApartByItsParser(): Unit = runBlocking {
        val moment = "2024-01-02T03:04:05Z"
        val uuid = "123e4567-e89b-12d3-a456-426614174000"
        assertEquals(Stamp.CaseUuid(Uuid.parse(uuid)), api("\"$uuid\"").stamps.get())
        assertDecodes<Stamp>("\"$moment\"", Stamp.CaseDateTime(Instant.parse(moment)))
        assertDecodes<Stamp>("\"$uuid\"", Stamp.CaseUuid(Uuid.parse(uuid)))
        assertDecodes<Stamp>("\"soon\"", Stamp.CaseString("soon"))
        assertDecodes<Precision>("1.5", Precision.CaseFloat(1.5f))
    }

    /** The check of each of these unions accepts exactly what its serializer reads, under every configuration. */
    @Test
    fun theCheckOfAUnionThatAsksAgreesWithItsSerializer() {
        assertAgree("Stage", Stage.serializer(), """{"status":"a"}""", """{"status":"c"}""", "{}", check = ::admitsStage)
        assertAgree(
            "Problem", Problem.serializer(), """{"errors":[],"note":5}""", """{"errors":["e"],"note":"n"}""",
            """{"errors":[{"code":"c"}]}""", check = ::admitsProblem,
        )
        assertAgree("Reading", Reading.serializer(), """{"p":null,"q":5}""", """{"p":"x","q":null}""", check = ::admitsReading)
        assertAgree("Rows", Rows.serializer(), """[["red"],["green","red"]]""", """[["a",null]]""", check = ::admitsRows)
        assertAgree("Lists", Lists.serializer(), """["red","green"]""", """["a"]""", check = ::admitsLists)
        assertAgree("Event", Event.serializer(), """{"at":"2024-01-02T03:04:05Z"}""", """{"at":"later"}""", check = ::admitsEvent)
        assertAgree(
            "Chain", Chain.serializer(), """{"name":"a","next":{"name":"b","digit":1}}""", """{"name":"a","word":"w"}""",
            check = ::admitsChain,
        )
        assertAgree(
            "Deep", Deep.serializer(), """{"p":{"p":{"p":{"p":{"a":"x"}}}}}""", """{"p":{"p":{"p":{"p":{"b":"x"}}}}}""",
            check = ::admitsDeep,
        )
        assertAgree("Bag", Bag.serializer(), """{"name":"n","k":"v"}""", """{"name":"n","k":1}""", check = ::admitsBag)
        assertAgree("Precision", Precision.serializer(), "1.5", check = ::admitsPrecision)
        assertAgree(
            "Stamp", Stamp.serializer(), "\"2024-01-02T03:04:05Z\"", "\"123e4567-e89b-12d3-a456-426614174000\"", "\"soon\"",
            check = ::admitsStamp,
        )
        assertAgree(
            "Asked", Asked.serializer(),
            """{"stage":{"status":"c"},"problem":{"errors":[],"note":5},"reading":{"p":null,"q":5},"rows":[["red"]],
               "lists":["a"],"event":{"at":"later"},"chain":{"name":"a"},"bag":{"name":"n","k":1},"precision":1.5,
               "stamp":"soon"}""",
            check = ::admitsAsked,
        )
    }
}
