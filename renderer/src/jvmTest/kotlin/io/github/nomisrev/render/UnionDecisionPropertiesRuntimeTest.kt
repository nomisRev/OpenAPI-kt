package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.decision.properties.Api
import io.github.nomisrev.render.test.client.union.decision.properties.Assigned
import io.github.nomisrev.render.test.client.union.decision.properties.AssignedOrUnassigned
import io.github.nomisrev.render.test.client.union.decision.properties.Unassigned
import io.github.nomisrev.render.test.client.union.decision.properties.BoxedOrWrapped
import io.github.nomisrev.render.test.client.union.decision.properties.Boxed
import io.github.nomisrev.render.test.client.union.decision.properties.ByName
import io.github.nomisrev.render.test.client.union.decision.properties.ByNumber
import io.github.nomisrev.render.test.client.union.decision.properties.ByNumberOrByName
import io.github.nomisrev.render.test.client.union.decision.properties.Counted
import io.github.nomisrev.render.test.client.union.decision.properties.CountedOrLabelled
import io.github.nomisrev.render.test.client.union.decision.properties.CountedOrLabelledOrAnything
import io.github.nomisrev.render.test.client.union.decision.properties.CountedsOrLabelleds
import io.github.nomisrev.render.test.client.union.decision.properties.Custom
import io.github.nomisrev.render.test.client.union.decision.properties.Detailed
import io.github.nomisrev.render.test.client.union.decision.properties.DetailedOrSimple
import io.github.nomisrev.render.test.client.union.decision.properties.Fraction
import io.github.nomisrev.render.test.client.union.decision.properties.Known
import io.github.nomisrev.render.test.client.union.decision.properties.Invalid
import io.github.nomisrev.render.test.client.union.decision.properties.KnownOrCustom
import io.github.nomisrev.render.test.client.union.decision.properties.Labelled
import io.github.nomisrev.render.test.client.union.decision.properties.MaybeCounted
import io.github.nomisrev.render.test.client.union.decision.properties.MaybeCountedOrLabelled
import io.github.nomisrev.render.test.client.union.decision.properties.NamedOwner
import io.github.nomisrev.render.test.client.union.decision.properties.NumberedOwner
import io.github.nomisrev.render.test.client.union.decision.properties.Problem
import io.github.nomisrev.render.test.client.union.decision.properties.Simple
import io.github.nomisrev.render.test.client.union.decision.properties.UnionSerializationException
import io.github.nomisrev.render.test.client.union.decision.properties.Err
import io.github.nomisrev.render.test.client.union.decision.properties.Ok
import io.github.nomisrev.render.test.client.union.decision.properties.OkOrErr
import io.github.nomisrev.render.test.client.union.decision.properties.V1
import io.github.nomisrev.render.test.client.union.decision.properties.V1OrV2
import io.github.nomisrev.render.test.client.union.decision.properties.V2
import io.github.nomisrev.render.test.client.union.decision.properties.Valid
import io.github.nomisrev.render.test.client.union.decision.properties.ValidOrInvalid
import io.github.nomisrev.render.test.client.union.decision.properties.Whole
import io.github.nomisrev.render.test.client.union.decision.properties.WholeOrFraction
import io.github.nomisrev.render.test.client.union.decision.properties.Wrapped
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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/union-decision-properties` golden, with the default `Json` and Ktor's `json()` (which
 * is lenient: a string property reads a number): object cases with the same keys are told apart by the value of a
 * property they declare differently, and the selected case decodes the whole object once. A malformed value for the
 * selected case is that case's own error; a property value no case admits fails with a
 * [UnionSerializationException] that names the property, carries the whole object and tried no case.
 */
class UnionDecisionPropertiesRuntimeTest {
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
    fun theKindOfAPropertySelectsTheCase(): Unit = runBlocking {
        // Ktor's lenient `json()` reads the number 5 as the string "5": the kind of the property decides, not that.
        assertEquals(CountedOrLabelled.CaseCounted(Counted(5)), api("{\"amount\":5}").countedOrLabelleds.get())
        assertEquals(CountedOrLabelled.CaseLabelled(Labelled("a")), api("{\"amount\":\"a\"}").countedOrLabelleds.get())
        assertDecodes<CountedOrLabelled>("{\"amount\":1,\"note\":\"n\"}", CountedOrLabelled.CaseCounted(Counted(1, "n")))
        assertDecodes<CountedOrLabelled>("{\"amount\":\"a\"}", CountedOrLabelled.CaseLabelled(Labelled("a")))
    }

    @Test
    fun aMalformedOtherPropertyIsTheSelectedCasesOwnError(): Unit = runBlocking {
        assertCaseError<CountedOrLabelled>("{\"amount\":1,\"note\":5}", "note")
        assertCaseError<CountedOrLabelled>("{\"amount\":\"a\",\"note\":5}", "note")
    }

    @Test
    fun aPropertyValueNoCaseAdmitsIsNoCase(): Unit = runBlocking {
        assertNoCase<CountedOrLabelled>("{\"amount\":true}", "expected 'amount' to be a string or a number")
        assertNoCase<CountedOrLabelled>("{\"amount\":null}", "expected 'amount' to be a string or a number")
        assertNoCase<CountedOrLabelled>("{\"note\":\"n\"}", "expected the key 'amount'")
        assertNoCase<CountedOrLabelled>("5", "expected an object")
    }

    @Test
    fun nullIsTheCaseWhosePropertyIsNullable(): Unit = runBlocking {
        assertDecodes<MaybeCountedOrLabelled>("{\"amount\":null}", MaybeCountedOrLabelled.CaseMaybeCounted(MaybeCounted(null)))
        assertDecodes<MaybeCountedOrLabelled>("{\"amount\":2}", MaybeCountedOrLabelled.CaseMaybeCounted(MaybeCounted(2)))
        assertDecodes<MaybeCountedOrLabelled>("{\"amount\":\"a\"}", MaybeCountedOrLabelled.CaseLabelled(Labelled("a")))
    }

    @Test
    fun theMembershipOfAnOptionalPropertySelectsTheCase(): Unit = runBlocking {
        assertEquals(KnownOrCustom.CaseCustom(Custom("n", "other")), api("{\"name\":\"n\",\"level\":\"other\"}").knownOrCustoms.get())
        assertDecodes<KnownOrCustom>("{\"name\":\"n\",\"level\":\"low\"}", KnownOrCustom.CaseKnown(Known("n", Known.Level.Low)))
        assertDecodes<KnownOrCustom>("{\"name\":\"n\",\"level\":\"other\"}", KnownOrCustom.CaseCustom(Custom("n", "other")))
        // Without the property, and with `null` for it, both read the object alike: the first case.
        assertDecodes<KnownOrCustom>("{\"name\":\"n\"}", KnownOrCustom.CaseKnown(Known("n")))
        assertEquals(KnownOrCustom.CaseKnown(Known("n")), decode<KnownOrCustom>("{\"name\":\"n\",\"level\":null}"))
        assertNoCase<KnownOrCustom>("{\"name\":\"n\",\"level\":5}", "expected 'level' to be a string")
        assertCaseError<KnownOrCustom>("{\"level\":\"low\"}", "name")
    }

    @Test
    fun anIntegralPropertySelectsTheIntegerCase(): Unit = runBlocking {
        assertEquals(WholeOrFraction.CaseFraction(Fraction(1.5)), api("{\"total\":1.5}").wholeOrFractions.get())
        assertDecodes<WholeOrFraction>("{\"total\":1}", WholeOrFraction.CaseWhole(Whole(1)))
        assertDecodes<WholeOrFraction>("{\"total\":1.5}", WholeOrFraction.CaseFraction(Fraction(1.5)))
        assertDecodes<WholeOrFraction>("{}", WholeOrFraction.CaseWhole(Whole()))
        assertNoCase<WholeOrFraction>("{\"total\":\"x\"}", "expected 'total' to be a number")
    }

    @Test
    fun theFirstElementOfAnArrayPropertySelectsTheCase(): Unit = runBlocking {
        assertEquals(
            DetailedOrSimple.CaseSimple(Simple("m", listOf("a"))),
            api("{\"message\":\"m\",\"errors\":[\"a\"]}").detailedOrSimples.get(),
        )
        assertDecodes<DetailedOrSimple>(
            "{\"message\":\"m\",\"errors\":[{\"code\":\"c\"}]}",
            DetailedOrSimple.CaseDetailed(Detailed("m", listOf(Problem("c")))),
        )
        assertDecodes<DetailedOrSimple>("{\"message\":\"m\",\"errors\":[\"a\",\"b\"]}", DetailedOrSimple.CaseSimple(Simple("m", listOf("a", "b"))))
        // An empty array and no array at all are read alike: the first case.
        assertDecodes<DetailedOrSimple>("{\"message\":\"m\",\"errors\":[]}", DetailedOrSimple.CaseDetailed(Detailed("m", emptyList())))
        assertDecodes<DetailedOrSimple>("{\"message\":\"m\"}", DetailedOrSimple.CaseDetailed(Detailed("m")))
        assertCaseError<DetailedOrSimple>("{\"message\":\"m\",\"errors\":[\"a\",{\"code\":\"c\"}]}", "code")
        assertNoCase<DetailedOrSimple>("{\"message\":\"m\",\"errors\":5}", "expected 'errors' to be an array")
        assertNoCase<DetailedOrSimple>(
            "{\"message\":\"m\",\"errors\":[1]}",
            "expected the first element of 'errors' to be a string or an object",
        )
    }

    @Test
    fun aPropertyOfAPropertySelectsTheCase(): Unit = runBlocking {
        assertEquals(ByNumberOrByName.CaseByNumber(ByNumber(NumberedOwner(7))), api("{\"owner\":{\"id\":7}}").byNumberOrByNames.get())
        assertDecodes<ByNumberOrByName>("{\"owner\":{\"id\":7}}", ByNumberOrByName.CaseByNumber(ByNumber(NumberedOwner(7))))
        assertDecodes<ByNumberOrByName>("{\"owner\":{\"id\":\"x\"}}", ByNumberOrByName.CaseByName(ByName(NamedOwner("x"))))
        assertNoCase<ByNumberOrByName>("{\"owner\":{\"id\":true}}", "expected 'id' of 'owner' to be a string or a number")
        assertNoCase<ByNumberOrByName>("{\"owner\":{}}", "expected 'owner' to have the key 'id'")
        assertNoCase<ByNumberOrByName>("{\"owner\":5}", "expected 'owner' to be an object")
        assertNoCase<ByNumberOrByName>("{}", "expected the key 'owner'")
    }

    @Test
    fun aPropertyNamedAsTheDecodedValueSelectsTheCase(): Unit = runBlocking {
        assertEquals(BoxedOrWrapped.CaseBoxed(Boxed(3)), api("{\"value\":3}").boxedOrWrappeds.get())
        assertDecodes<BoxedOrWrapped>("{\"value\":3}", BoxedOrWrapped.CaseBoxed(Boxed(3)))
        assertDecodes<BoxedOrWrapped>("{\"value\":\"w\"}", BoxedOrWrapped.CaseWrapped(Wrapped("w")))
        assertNoCase<BoxedOrWrapped>("{\"value\":[]}", "expected 'value' to be a string or a number")
    }

    @Test
    fun anObjectNoTypedCaseAdmitsIsTheFreeFormCase(): Unit = runBlocking {
        assertEquals(
            CountedOrLabelledOrAnything.CaseCounted(Counted(5)),
            api("{\"amount\":5}").countedOrLabelledOrAnythings.get(),
        )
        assertDecodes<CountedOrLabelledOrAnything>("{\"amount\":\"a\"}", CountedOrLabelledOrAnything.CaseLabelled(Labelled("a")))
        val flagged = buildJsonObject { put("amount", true) }
        assertDecodes<CountedOrLabelledOrAnything>("{\"amount\":true}", CountedOrLabelledOrAnything.CaseJsonElement(flagged))
        assertDecodes<CountedOrLabelledOrAnything>("{\"x\":1}", CountedOrLabelledOrAnything.CaseJsonElement(buildJsonObject { put("x", 1) }))
        assertDecodes<CountedOrLabelledOrAnything>("[1]", CountedOrLabelledOrAnything.CaseJsonElement(buildJsonArray { add(JsonPrimitive(1)) }))
        // A typed case that is selected and does not admit the object: no other case does, so it is any JSON.
        assertDecodes<CountedOrLabelledOrAnything>(
            "{\"amount\":1,\"note\":5}",
            CountedOrLabelledOrAnything.CaseJsonElement(buildJsonObject { put("amount", 1); put("note", 5) }),
        )
    }

    /** Only `Unassigned` admits `null` for `app`: `null` selects it, and its error is then its own. */
    @Test
    fun aNullPropertySelectsTheCaseThatAdmitsNullThere(): Unit = runBlocking {
        assertEquals(
            AssignedOrUnassigned.CaseUnassigned(Unassigned("a", null)),
            api("{\"assignee\":\"a\",\"app\":null}").assignedOrUnassigneds.get(),
        )
        assertDecodes<AssignedOrUnassigned>("{\"assignee\":\"a\",\"app\":null}", AssignedOrUnassigned.CaseUnassigned(Unassigned("a", null)))
        // Any other value both read alike: the first case.
        assertDecodes<AssignedOrUnassigned>("{\"assignee\":\"a\",\"app\":\"x\"}", AssignedOrUnassigned.CaseAssigned(Assigned("a", "x")))
        assertCaseError<AssignedOrUnassigned>("{\"assignee\":5,\"app\":null}", "assignee")
    }

    @Test
    fun thePropertyOfTheFirstElementSelectsTheArrayCase(): Unit = runBlocking {
        assertEquals(
            CountedsOrLabelleds.CaseCountedList(listOf(Counted(5))),
            api("[{\"amount\":5}]").countedsOrLabelledss.get(),
        )
        assertDecodes<CountedsOrLabelleds>("[{\"amount\":\"a\"},{\"amount\":\"b\"}]", CountedsOrLabelleds.CaseLabelledList(listOf(Labelled("a"), Labelled("b"))))
        assertDecodes<CountedsOrLabelleds>("[]", CountedsOrLabelleds.CaseCountedList(emptyList()))
        assertCaseError<CountedsOrLabelleds>("[{\"amount\":1},{\"amount\":\"a\"}]", "a")
        assertNoCase<CountedsOrLabelleds>("[{\"note\":\"n\"}]", "expected the first element to have the key 'amount'")
        assertNoCase<CountedsOrLabelleds>("[{\"amount\":true}]", "expected 'amount' of the first element to be a string or a number")
    }

    /** Both cases admit `null` for `carrier`, which is declared first: `valid` tells every object apart. */
    @Test
    fun thePropertyThatTellsEveryObjectApartDecides(): Unit = runBlocking {
        assertEquals(
            ValidOrInvalid.CaseValid(Valid(null, Valid.Valid.True)),
            api("{\"carrier\":null,\"valid\":true}").validOrInvalids.get(),
        )
        assertDecodes<ValidOrInvalid>("{\"valid\":false}", ValidOrInvalid.CaseInvalid(Invalid(valid = Invalid.Valid.False)))
        assertTrue(decode<ValidOrInvalid>("{\"carrier\":null,\"valid\":false}") is ValidOrInvalid.CaseInvalid)
        // No case is tried: an object that is malformed for its case is that case's own error.
        assertCaseError<ValidOrInvalid>("{\"valid\":true}", "carrier")
        assertNoCase<ValidOrInvalid>("{\"carrier\":null}", "expected the key 'valid'")
        assertNoCase<ValidOrInvalid>("{\"valid\":\"yes\"}", "expected 'valid' to be a boolean")
    }

    /** `data` is `Ok`'s key, but an error carries it as `null`: the required `success` decides, not the key. */
    @Test
    fun aRequiredBooleanTagDecidesBeforeAnOptionalKey(): Unit = runBlocking {
        assertEquals(
            OkOrErr.CaseErr(Err(Err.Success.False, error = "boom")),
            api("{\"success\":false,\"error\":\"boom\"}").okOrErrs.get(),
        )
        // Where unknown keys are ignored it is the error; the default `Json` refuses `data`, which `Err` does not declare.
        val lenient = Json { ignoreUnknownKeys = true }
        assertEquals(
            OkOrErr.CaseErr(Err(Err.Success.False, error = "boom")),
            lenient.decodeFromString(serializer<OkOrErr>(), "{\"success\":false,\"data\":null,\"error\":\"boom\"}"),
        )
        assertCaseError<OkOrErr>("{\"success\":false,\"data\":null,\"error\":\"boom\"}", "data")
        val ok = decode<OkOrErr>("{\"success\":true,\"data\":\"d\"}")
        assertTrue(ok is OkOrErr.CaseOk && ok.value.success == Ok.Success.True, "$ok")
        assertNoCase<OkOrErr>("{\"data\":\"d\"}", "expected the key 'success'")
    }

    @Test
    fun aRequiredIntegerTagDecides(): Unit = runBlocking {
        assertEquals(V1OrV2.CaseV1(V1(V1.Version.`1`, name = "n")), api("{\"version\":1,\"name\":\"n\"}").v1OrV2s.get())
        assertTrue(decode<V1OrV2>("{\"version\":3,\"title\":\"t\"}") is V1OrV2.CaseV2)
        assertNoCase<V1OrV2>("{\"version\":4}", "expected 'version' to be one of [1, 2, 3]")
    }
}
