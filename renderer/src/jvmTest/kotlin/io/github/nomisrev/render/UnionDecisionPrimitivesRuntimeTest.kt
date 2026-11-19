package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.decision.primitives.Api
import io.github.nomisrev.render.test.client.union.decision.primitives.Code
import io.github.nomisrev.render.test.client.union.decision.primitives.CodeOrColor
import io.github.nomisrev.render.test.client.union.decision.primitives.CodeOrCount
import io.github.nomisrev.render.test.client.union.decision.primitives.Color
import io.github.nomisrev.render.test.client.union.decision.primitives.ColorOrLight
import io.github.nomisrev.render.test.client.union.decision.primitives.ColorOrSize
import io.github.nomisrev.render.test.client.union.decision.primitives.ColorOrAnything
import io.github.nomisrev.render.test.client.union.decision.primitives.ColorOrSizeOrAnything
import io.github.nomisrev.render.test.client.union.decision.primitives.IdOrAnything
import io.github.nomisrev.render.test.client.union.decision.primitives.SmallOrAnything
import io.github.nomisrev.render.test.client.union.decision.primitives.ColorOrText
import io.github.nomisrev.render.test.client.union.decision.primitives.ColorOrTextOrCount
import io.github.nomisrev.render.test.client.union.decision.primitives.DayOrIdOrText
import io.github.nomisrev.render.test.client.union.decision.primitives.Flag
import io.github.nomisrev.render.test.client.union.decision.primitives.FlagOrBit
import io.github.nomisrev.render.test.client.union.decision.primitives.Light
import io.github.nomisrev.render.test.client.union.decision.primitives.MaybeCode
import io.github.nomisrev.render.test.client.union.decision.primitives.MaybeCodeOrCount
import io.github.nomisrev.render.test.client.union.decision.primitives.Quarter
import io.github.nomisrev.render.test.client.union.decision.primitives.QuarterOrAmount
import io.github.nomisrev.render.test.client.union.decision.primitives.Ratio
import io.github.nomisrev.render.test.client.union.decision.primitives.RatioOrAmount
import io.github.nomisrev.render.test.client.union.decision.primitives.Size
import io.github.nomisrev.render.test.client.union.decision.primitives.SmallOrAmount
import io.github.nomisrev.render.test.client.union.decision.primitives.SmallOrBig
import io.github.nomisrev.render.test.client.union.decision.primitives.SmallOrBigOrAmount
import io.github.nomisrev.render.test.client.union.decision.primitives.UnionSerializationException
import io.github.nomisrev.render.test.client.union.decision.primitives.WhenOrId
import io.github.nomisrev.render.test.client.union.decision.primitives.WhenOrIdOrAnything
import io.github.nomisrev.render.test.client.union.decision.primitives.WhenOrText
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Runtime check for the `client/union-decision-primitives` golden, with the default `Json` and Ktor's `json()`: a
 * union of primitives selects its case by enum membership, the shape of a number or the format of a string, and
 * decodes it once. Every case decodes and round trips; a malformed value for the selected case fails with that case's
 * own error; a value no case admits fails with a [UnionSerializationException] that says what was expected.
 */
@OptIn(ExperimentalTime::class, ExperimentalUuidApi::class)
class UnionDecisionPrimitivesRuntimeTest {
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

    /** No case admits [json]: the error says so, with the value and what was [expected]. */
    private inline fun <reified T> assertNoCase(json: String, expected: String) {
        val error = assertFailsWith<UnionSerializationException> { decode<T>(json) }
        val message = error.message.orEmpty()
        assertTrue(expected in message, "Expected '$expected' in: $message")
        assertTrue(Json.parseToJsonElement(json).toString() in message, "Expected the payload in: $message")
    }

    /** [json] is malformed for the case it selects: that case's own error, mentioning [text], not a union error. */
    private inline fun <reified T> assertCaseError(json: String, text: String) {
        val error = assertFailsWith<SerializationException> { decode<T>(json) }
        assertFalse(error is UnionSerializationException, "Expected the case's own error, but was: ${error.message}")
        assertTrue(text in error.message.orEmpty(), "Expected '$text' in: ${error.message}")
    }

    @Test
    fun aStringEnumMemberIsTheEnumAndAnyOtherStringTheString(): Unit = runBlocking {
        assertEquals(ColorOrText.CaseColor(Color.Red), api("\"red\"").colorOrTexts.get())
        assertDecodes<ColorOrText>("\"green\"", ColorOrText.CaseColor(Color.Green))
        assertDecodes<ColorOrText>("\"blue\"", ColorOrText.CaseString("blue"))
        assertDecodes<ColorOrText>("\"Red\"", ColorOrText.CaseString("Red"))
        assertNoCase<ColorOrText>("1", "expected a string")
    }

    @Test
    fun aStringEnumMemberIsTheEnumBelowTheKind(): Unit = runBlocking {
        assertEquals(ColorOrTextOrCount.CaseColor(Color.Green), api("\"green\"").colorOrTextOrCounts.get())
        assertDecodes<ColorOrTextOrCount>("\"red\"", ColorOrTextOrCount.CaseColor(Color.Red))
        assertDecodes<ColorOrTextOrCount>("\"x\"", ColorOrTextOrCount.CaseString("x"))
        assertDecodes<ColorOrTextOrCount>("5", ColorOrTextOrCount.CaseLong(5))
        assertCaseError<ColorOrTextOrCount>("5.5", "5.5")
        assertNoCase<ColorOrTextOrCount>("true", "expected a string or a number")
    }

    @Test
    fun twoStringEnumsSelectByMembershipAndAStringInNeitherIsNoCase(): Unit = runBlocking {
        assertEquals(ColorOrSize.CaseColor(Color.Red), api("\"red\"").colorOrSizes.get())
        assertDecodes<ColorOrSize>("\"green\"", ColorOrSize.CaseColor(Color.Green))
        assertDecodes<ColorOrSize>("\"small\"", ColorOrSize.CaseSize(Size.Small))
        assertDecodes<ColorOrSize>("\"large\"", ColorOrSize.CaseSize(Size.Large))
        assertNoCase<ColorOrSize>("\"blue\"", "expected one of [red, green, small, large]")
        assertNoCase<ColorOrSize>("1", "expected a string")
    }

    @Test
    fun aValueTwoStringEnumsShareIsStillTried(): Unit = runBlocking {
        assertEquals(ColorOrLight.CaseColor(Color.Red), api("\"red\"").colorOrLights.get())
        assertDecodes<ColorOrLight>("\"amber\"", ColorOrLight.CaseLight(Light.Amber))
        // Both list `green`: tried in order, as today, so the first.
        assertDecodes<ColorOrLight>("\"green\"", ColorOrLight.CaseColor(Color.Green))
        assertNoCase<ColorOrLight>("\"blue\"", "expected one of [red, green, amber]")
    }

    @Test
    fun anIntegerEnumMemberIsTheEnumAndAnyOtherIntegerTheInteger(): Unit = runBlocking {
        assertEquals(CodeOrCount.CaseCode(Code.`300`), api("300").codeOrCounts.get())
        assertDecodes<CodeOrCount>("600", CodeOrCount.CaseCode(Code.`600`))
        assertDecodes<CodeOrCount>("5", CodeOrCount.CaseLong(5))
        assertDecodes<CodeOrCount>("301", CodeOrCount.CaseLong(301))
        // Not an integer, so not a member: the integer case's own error.
        assertCaseError<CodeOrCount>("300.5", "300.5")
        assertNoCase<CodeOrCount>("\"300\"", "expected a number")
    }

    @Test
    fun anIntegerEnumNextToAStringEnumIsSelectedByTheKind(): Unit = runBlocking {
        assertEquals(CodeOrColor.CaseCode(Code.`600`), api("600").codeOrColors.get())
        assertDecodes<CodeOrColor>("300", CodeOrColor.CaseCode(Code.`300`))
        assertDecodes<CodeOrColor>("\"red\"", CodeOrColor.CaseColor(Color.Red))
        assertCaseError<CodeOrColor>("601", "601")
        assertCaseError<CodeOrColor>("\"blue\"", "blue")
        assertNoCase<CodeOrColor>("true", "expected a string or a number")
    }

    @Test
    fun aBooleanEnumMemberIsTheEnumAndTheOtherBooleanTheBoolean(): Unit = runBlocking {
        assertEquals(FlagOrBit.CaseFlag(Flag.True), api("true").flagOrBits.get())
        assertDecodes<FlagOrBit>("false", FlagOrBit.CaseBoolean(false))
        assertDecodes<FlagOrBit>("\"true\"", FlagOrBit.CaseString("true"))
        assertNoCase<FlagOrBit>("1", "expected a string or a boolean")
    }

    @Test
    fun aNumberEnumMemberIsTheEnumAndAnyOtherNumberTheNumber(): Unit = runBlocking {
        assertEquals(RatioOrAmount.CaseRatio(Ratio.`05`), api("0.5").ratioOrAmounts.get())
        assertDecodes<RatioOrAmount>("1.5", RatioOrAmount.CaseRatio(Ratio.`15`))
        assertEquals(RatioOrAmount.CaseRatio(Ratio.`05`), decode<RatioOrAmount>("0.50"))
        assertDecodes<RatioOrAmount>("2.0", RatioOrAmount.CaseDouble(2.0))
        assertEquals(RatioOrAmount.CaseDouble(1.0), decode<RatioOrAmount>("1"))
        assertNoCase<RatioOrAmount>("\"0.5\"", "expected a number")
    }

    @Test
    fun aFloatEnumMemberIsTheEnumAndAnyOtherNumberTheNumber(): Unit = runBlocking {
        assertEquals(QuarterOrAmount.CaseQuarter(Quarter.`025`), api("0.25").quarterOrAmounts.get())
        assertDecodes<QuarterOrAmount>("0.5", QuarterOrAmount.CaseDouble(0.5))
        assertNoCase<QuarterOrAmount>("null", "expected a number")
    }

    /**
     * An integer enum with a `null` member is the integer enum of its other members, and nullable: the case is
     * selected by its member `300`, any other integer is the integer, and the JSON `null` is the Kotlin `null` of the
     * nullable union, not a case.
     */
    @Test
    fun anIntegerEnumWithANullMemberIsSelectedByItsNumbersAndNullIsKotlinNull(): Unit = runBlocking {
        assertEquals(MaybeCodeOrCount.CaseLong(5), api("5").maybeCodeOrCounts.get())
        assertEquals(MaybeCodeOrCount.CaseMaybeCode(MaybeCode.`300`), api("300").maybeCodeOrCounts.get())
        assertEquals(null, api("null").maybeCodeOrCounts.get())
        assertDecodes<MaybeCodeOrCount>("300", MaybeCodeOrCount.CaseMaybeCode(MaybeCode.`300`))
        assertDecodes<MaybeCodeOrCount>("600", MaybeCodeOrCount.CaseLong(600))
        assertDecodes<MaybeCodeOrCount?>("null", null)
        assertNoCase<MaybeCodeOrCount>("\"300\"", "expected a number")
        assertNoCase<MaybeCodeOrCount>("true", "expected a number")
    }

    @Test
    fun anInt32IsTheIntegerCaseAndAnyOtherNumberTheNumber(): Unit = runBlocking {
        assertEquals(SmallOrAmount.CaseInt(5), api("5").smallOrAmounts.get())
        assertDecodes<SmallOrAmount>("-7", SmallOrAmount.CaseInt(-7))
        assertDecodes<SmallOrAmount>("5.5", SmallOrAmount.CaseDouble(5.5))
        assertEquals(SmallOrAmount.CaseDouble(3.0E9), decode<SmallOrAmount>("3000000000"))
        assertNoCase<SmallOrAmount>("\"5\"", "expected a number")
    }

    @Test
    fun anInt32AnInt64AndANumberAreSelectedByTheRange(): Unit = runBlocking {
        assertEquals(SmallOrBigOrAmount.CaseInt(5), api("5").smallOrBigOrAmounts.get())
        assertDecodes<SmallOrBigOrAmount>("3000000000", SmallOrBigOrAmount.CaseLong(3_000_000_000))
        assertDecodes<SmallOrBigOrAmount>("5.5", SmallOrBigOrAmount.CaseDouble(5.5))
        assertEquals(SmallOrBigOrAmount.CaseDouble(1.0E20), decode<SmallOrBigOrAmount>("100000000000000000000"))
    }

    @Test
    fun aFractionalNumberIsNoCaseOfAnInt32OrAnInt64(): Unit = runBlocking {
        assertEquals(SmallOrBig.CaseInt(5), api("5").smallOrBigs.get())
        assertDecodes<SmallOrBig>("3000000000", SmallOrBig.CaseLong(3_000_000_000))
        assertNoCase<SmallOrBig>("5.5", "expected an integer")
        assertNoCase<SmallOrBig>("100000000000000000000", "expected an integer")
        assertNoCase<SmallOrBig>("\"5\"", "expected a number")
    }

    @Test
    fun aStringThatParsesAsADateTimeIsTheDateTimeAndAnyOtherTheString(): Unit = runBlocking {
        val instant = Instant.parse("2024-01-02T03:04:05Z")
        assertEquals(WhenOrText.CaseDateTime(instant), api("\"2024-01-02T03:04:05Z\"").whenOrTexts.get())
        assertDecodes<WhenOrText>("\"2024-01-02T03:04:05Z\"", WhenOrText.CaseDateTime(instant))
        assertDecodes<WhenOrText>("\"hello\"", WhenOrText.CaseString("hello"))
        // Decision 4: a malformed date-time is the string.
        assertDecodes<WhenOrText>("\"2024-13-02T03:04:05Z\"", WhenOrText.CaseString("2024-13-02T03:04:05Z"))
        assertNoCase<WhenOrText>("1", "expected a string")
    }

    @Test
    fun aDateAUuidAndAStringAreSelectedByParsing(): Unit = runBlocking {
        val uuid = Uuid.parse("123e4567-e89b-12d3-a456-426614174000")
        assertEquals(DayOrIdOrText.CaseDate(LocalDate(2024, 1, 2)), api("\"2024-01-02\"").dayOrIdOrTexts.get())
        assertDecodes<DayOrIdOrText>("\"2024-01-02\"", DayOrIdOrText.CaseDate(LocalDate(2024, 1, 2)))
        assertDecodes<DayOrIdOrText>("\"123e4567-e89b-12d3-a456-426614174000\"", DayOrIdOrText.CaseUuid(uuid))
        assertDecodes<DayOrIdOrText>("\"hello\"", DayOrIdOrText.CaseString("hello"))
        assertNoCase<DayOrIdOrText>("true", "expected a string")
    }

    @Test
    fun aStringOfNeitherFormatIsNoCase(): Unit = runBlocking {
        val uuid = Uuid.parse("123e4567-e89b-12d3-a456-426614174000")
        val instant = Instant.parse("2024-01-02T03:04:05Z")
        assertEquals(WhenOrId.CaseDateTime(instant), api("\"2024-01-02T03:04:05Z\"").whenOrIds.get())
        assertDecodes<WhenOrId>("\"123e4567-e89b-12d3-a456-426614174000\"", WhenOrId.CaseUuid(uuid))
        assertNoCase<WhenOrId>("\"hello\"", "expected a string of format date-time or uuid")
        assertNoCase<WhenOrId>("1", "expected a string")
    }

    @Test
    fun aStringNoEnumListsIsTheFreeFormCase(): Unit = runBlocking {
        assertEquals(ColorOrSizeOrAnything.CaseColor(Color.Red), api("\"red\"").colorOrSizeOrAnythings.get())
        assertDecodes<ColorOrSizeOrAnything>("\"small\"", ColorOrSizeOrAnything.CaseSize(Size.Small))
        assertDecodes<ColorOrSizeOrAnything>("\"blue\"", ColorOrSizeOrAnything.CaseJsonElement(JsonPrimitive("blue")))
        assertDecodes<ColorOrSizeOrAnything>("1", ColorOrSizeOrAnything.CaseJsonElement(JsonPrimitive(1)))
        assertDecodes<ColorOrSizeOrAnything>("{}", ColorOrSizeOrAnything.CaseJsonElement(JsonObject(emptyMap())))
    }

    @Test
    fun aStringOfNoFormatIsTheFreeFormCase(): Unit = runBlocking {
        val uuid = Uuid.parse("123e4567-e89b-12d3-a456-426614174000")
        val instant = Instant.parse("2024-01-02T03:04:05Z")
        assertEquals(WhenOrIdOrAnything.CaseDateTime(instant), api("\"2024-01-02T03:04:05Z\"").whenOrIdOrAnythings.get())
        assertDecodes<WhenOrIdOrAnything>("\"123e4567-e89b-12d3-a456-426614174000\"", WhenOrIdOrAnything.CaseUuid(uuid))
        assertDecodes<WhenOrIdOrAnything>("\"hello\"", WhenOrIdOrAnything.CaseJsonElement(JsonPrimitive("hello")))
        assertDecodes<WhenOrIdOrAnything>("true", WhenOrIdOrAnything.CaseJsonElement(JsonPrimitive(true)))
    }

    @Test
    fun nextToAFreeFormCaseOneEnumFormatOrIntegerIsSelectedOnlyForItsValues(): Unit = runBlocking {
        assertEquals(ColorOrAnything.CaseColor(Color.Red), api("\"red\"").colorOrAnythings.get())
        assertDecodes<ColorOrAnything>("\"blue\"", ColorOrAnything.CaseJsonElement(JsonPrimitive("blue")))
        assertDecodes<ColorOrAnything>("1", ColorOrAnything.CaseJsonElement(JsonPrimitive(1)))

        val uuid = Uuid.parse("123e4567-e89b-12d3-a456-426614174000")
        assertDecodes<IdOrAnything>("\"123e4567-e89b-12d3-a456-426614174000\"", IdOrAnything.CaseUuid(uuid))
        assertDecodes<IdOrAnything>("\"hello\"", IdOrAnything.CaseJsonElement(JsonPrimitive("hello")))

        assertDecodes<SmallOrAnything>("1", SmallOrAnything.CaseInt(1))
        assertDecodes<SmallOrAnything>("1.5", SmallOrAnything.CaseJsonElement(JsonPrimitive(1.5)))
        assertDecodes<SmallOrAnything>("3000000000", SmallOrAnything.CaseJsonElement(JsonPrimitive(3000000000)))
    }
}
