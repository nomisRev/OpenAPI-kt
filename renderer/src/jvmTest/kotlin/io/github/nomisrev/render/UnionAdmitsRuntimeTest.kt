package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.admits.Amount
import io.github.nomisrev.render.test.client.union.admits.Animal
import io.github.nomisrev.render.test.client.union.admits.Api
import io.github.nomisrev.render.test.client.union.admits.Big
import io.github.nomisrev.render.test.client.union.admits.Blob
import io.github.nomisrev.render.test.client.union.admits.Color
import io.github.nomisrev.render.test.client.union.admits.Count
import io.github.nomisrev.render.test.client.union.admits.Counted
import io.github.nomisrev.render.test.client.union.admits.Day
import io.github.nomisrev.render.test.client.union.admits.Empty
import io.github.nomisrev.render.test.client.union.admits.Everything
import io.github.nomisrev.render.test.client.union.admits.Flag
import io.github.nomisrev.render.test.client.union.admits.Fraction
import io.github.nomisrev.render.test.client.union.admits.Id
import io.github.nomisrev.render.test.client.union.admits.Key
import io.github.nomisrev.render.test.client.union.admits.Labels
import io.github.nomisrev.render.test.client.union.admits.Level
import io.github.nomisrev.render.test.client.union.admits.Loose
import io.github.nomisrev.render.test.client.union.admits.MaybeColor
import io.github.nomisrev.render.test.client.union.admits.MaybeName
import io.github.nomisrev.render.test.client.union.admits.Moment
import io.github.nomisrev.render.test.client.union.admits.Name
import io.github.nomisrev.render.test.client.union.admits.Nully
import io.github.nomisrev.render.test.client.union.admits.Open
import io.github.nomisrev.render.test.client.union.admits.OpenColor
import io.github.nomisrev.render.test.client.union.admits.Owner
import io.github.nomisrev.render.test.client.union.admits.Payment
import io.github.nomisrev.render.test.client.union.admits.Pet
import io.github.nomisrev.render.test.client.union.admits.Pets
import io.github.nomisrev.render.test.client.union.admits.Portion
import io.github.nomisrev.render.test.client.union.admits.Ratio
import io.github.nomisrev.render.test.client.union.admits.Rows
import io.github.nomisrev.render.test.client.union.admits.Total
import io.github.nomisrev.render.test.client.union.admits.Trigger
import io.github.nomisrev.render.test.client.union.admits.Truth
import io.github.nomisrev.render.test.client.union.admits.admitsAmount
import io.github.nomisrev.render.test.client.union.admits.admitsAnimal
import io.github.nomisrev.render.test.client.union.admits.admitsBig
import io.github.nomisrev.render.test.client.union.admits.admitsBlob
import io.github.nomisrev.render.test.client.union.admits.admitsBoolean
import io.github.nomisrev.render.test.client.union.admits.admitsByteArray
import io.github.nomisrev.render.test.client.union.admits.admitsColor
import io.github.nomisrev.render.test.client.union.admits.admitsCount
import io.github.nomisrev.render.test.client.union.admits.admitsCounted
import io.github.nomisrev.render.test.client.union.admits.admitsDay
import io.github.nomisrev.render.test.client.union.admits.admitsDouble
import io.github.nomisrev.render.test.client.union.admits.admitsEmpty
import io.github.nomisrev.render.test.client.union.admits.admitsEverything
import io.github.nomisrev.render.test.client.union.admits.admitsFlag
import io.github.nomisrev.render.test.client.union.admits.admitsFloat
import io.github.nomisrev.render.test.client.union.admits.admitsFraction
import io.github.nomisrev.render.test.client.union.admits.admitsId
import io.github.nomisrev.render.test.client.union.admits.admitsInstant
import io.github.nomisrev.render.test.client.union.admits.admitsInt
import io.github.nomisrev.render.test.client.union.admits.admitsKey
import io.github.nomisrev.render.test.client.union.admits.admitsLabels
import io.github.nomisrev.render.test.client.union.admits.admitsLevel
import io.github.nomisrev.render.test.client.union.admits.admitsLocalDate
import io.github.nomisrev.render.test.client.union.admits.admitsLong
import io.github.nomisrev.render.test.client.union.admits.admitsLoose
import io.github.nomisrev.render.test.client.union.admits.admitsMaybeColor
import io.github.nomisrev.render.test.client.union.admits.admitsMaybeName
import io.github.nomisrev.render.test.client.union.admits.admitsMoment
import io.github.nomisrev.render.test.client.union.admits.admitsName
import io.github.nomisrev.render.test.client.union.admits.admitsNully
import io.github.nomisrev.render.test.client.union.admits.admitsOpen
import io.github.nomisrev.render.test.client.union.admits.admitsOpenColor
import io.github.nomisrev.render.test.client.union.admits.admitsOwner
import io.github.nomisrev.render.test.client.union.admits.admitsPayment
import io.github.nomisrev.render.test.client.union.admits.admitsPet
import io.github.nomisrev.render.test.client.union.admits.admitsPets
import io.github.nomisrev.render.test.client.union.admits.admitsPortion
import io.github.nomisrev.render.test.client.union.admits.admitsRatio
import io.github.nomisrev.render.test.client.union.admits.admitsRows
import io.github.nomisrev.render.test.client.union.admits.admitsString
import io.github.nomisrev.render.test.client.union.admits.admitsTotal
import io.github.nomisrev.render.test.client.union.admits.admitsTruth
import io.github.nomisrev.render.test.client.union.admits.admitsUnit
import io.github.nomisrev.render.test.client.union.admits.admitsUuid
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.DefaultJson
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ByteArraySerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Runtime check for the `client/union-admits` golden: a generated check, `admitsX(value, json)`, accepts exactly the
 * JSON values that the serializer of `X` reads with that `Json`. A check that is stricter refuses valid values, one
 * that is looser selects a case that then throws, so this is the requirement the checks stand on.
 *
 * For each kind of model the check and the real serializer run over the same values, and must agree on every one,
 * under each `Json` of [configurations]: the default, each setting that changes what a serializer reads
 * (`ignoreUnknownKeys`, `isLenient`, `coerceInputValues`, `explicitNulls`, `decodeEnumsCaseInsensitive`,
 * `allowSpecialFloatingPointValues`), Ktor's `DefaultJson`, and all of them together. The values are [atoms] (one or
 * more of every JSON kind and spelling), the examples of the model, and every example with each of its parts in turn
 * removed, replaced by each atom, or joined by an unknown key ([variants]): valid and invalid ones, which the test
 * asserts too.
 */
@OptIn(ExperimentalSerializationApi::class, ExperimentalUuidApi::class, ExperimentalTime::class)
class UnionAdmitsRuntimeTest {
    private val configurations: Map<String, Json> = linkedMapOf(
        "default" to Json,
        "ignoreUnknownKeys" to Json { ignoreUnknownKeys = true },
        "isLenient" to Json { isLenient = true },
        "coerceInputValues" to Json { coerceInputValues = true },
        "explicitNulls = false" to Json { explicitNulls = false },
        "coerceInputValues, explicitNulls = false" to Json { coerceInputValues = true; explicitNulls = false },
        "decodeEnumsCaseInsensitive" to Json { decodeEnumsCaseInsensitive = true },
        "allowSpecialFloatingPointValues" to Json { allowSpecialFloatingPointValues = true },
        "Ktor's DefaultJson" to DefaultJson,
        "every setting" to Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
            explicitNulls = false
            decodeEnumsCaseInsensitive = true
            allowSpecialFloatingPointValues = true
        },
    )

    private fun parse(text: String): JsonElement = Json.parseToJsonElement(text)

    /** Values of every JSON kind, and the spellings a serializer may or may not read as another kind. */
    private val atoms: List<JsonElement> = listOf(
        "null", "true", "false", "\"true\"", "0", "1", "-1", "2", "1.0", "1.5", "0.5", "1e2", "1E400", "\"1\"", "\"1.5\"",
        "2147483648", "9007199254740993", "9223372036854775808", "200", "\"\"", "\"a\"", "\"red\"", "\"RED\"", "\"null\"",
        "\"NaN\"", "\"Infinity\"", "\"happy\"", "\"card\"", "\"cat\"", "\"2024-01-02\"", "\"2024-01-02T03:04:05Z\"",
        "\"2024-13-02\"", "\"2024-02-30\"", "\"2024-1-2\"", "\"20240102\"", "\"+12024-01-02\"", "\"-0001-01-01\"",
        "\"12024-01-02\"", "\"2024-01-02T03:04:05\"", "\"2024-01-02t03:04:05z\"", "\"2024-01-02T03:04:05.123456789+01:30\"",
        "\"2024-01-02T24:00:00Z\"", "\"2024-01-02 03:04:05Z\"", "\" 2024-01-02\"",
        "\"123e4567-e89b-12d3-a456-426614174000\"", "\"123e4567e89b12d3a456426614174000\"",
        "\"123E4567-E89B-12D3-A456-42661417400\"", "\"{123e4567-e89b-12d3-a456-426614174000}\"",
        "[]", "[1]", "[\"a\"]", "[null]", "[[]]", "{}", "{\"a\":1}", "{\"id\":1}", "{\"name\":\"x\"}",
    ).map(::parse) + listOf(
        // What a lenient parser reads from an unquoted word: a literal that is no string.
        Json { isLenient = true }.parseToJsonElement("word"),
        Json { isLenient = true }.parseToJsonElement("red"),
    )

    /** [this] with each of its parts in turn removed, replaced by each atom, or joined by another. */
    private fun JsonElement.variants(): Sequence<JsonElement> = sequence {
        yieldAll(atoms)
        when (val value = this@variants) {
            is JsonObject -> {
                yield(JsonObject(value + ("unknownKey" to JsonPrimitive(1))))
                value.forEach { [key, part] ->
                    yield(JsonObject(value - key))
                    part.variants().forEach { yield(JsonObject(value + (key to it))) }
                }
            }
            is JsonArray -> {
                yield(JsonArray(emptyList()))
                atoms.forEach { yield(JsonArray(value + it)) }
                value.forEachIndexed { index, part ->
                    part.variants().forEach { variant -> yield(JsonArray(value.toMutableList().also { it[index] = variant })) }
                }
            }
            else -> Unit
        }
    }

    /**
     * The check and the serializer agree on every value, under every configuration; and under each, the values have
     * one the serializer reads and one it refuses.
     */
    private fun <T> assertAgree(
        name: String,
        serializer: KSerializer<T>,
        vararg examples: String,
        check: (JsonElement, Json) -> Boolean,
    ) {
        val seeds = examples.map(::parse)
        val values = (atoms + seeds + seeds.flatMap { it.variants() }).distinct()
        val disagreements = mutableListOf<String>()
        configurations.forEach { [configuration, json] ->
            var read = 0
            values.forEach { value ->
                val reads = try {
                    json.decodeFromJsonElement(serializer, value)
                    true
                } catch (e: IllegalArgumentException) {
                    false
                } catch (e: IndexOutOfBoundsException) {
                    // kotlinx.serialization, for a primitive serializer that is given an object or an array.
                    false
                }
                if (reads) read++
                if (check(value, json) != reads) {
                    disagreements += "[$configuration] $value: the serializer ${if (reads) "reads" else "refuses"} it, the check " +
                        if (reads) "refuses it" else "admits it"
                }
            }
            assertTrue(read > 0, "$name [$configuration]: no value is read, of ${values.size}")
            assertTrue(read < values.size, "$name [$configuration]: every value is read, of ${values.size}")
        }
        assertTrue(
            disagreements.isEmpty(),
            "$name: the check and the serializer disagree on ${disagreements.size} of ${values.size * configurations.size}:\n" +
                disagreements.take(25).joinToString("\n"),
        )
    }

    private val owner = """{"id":7}"""
    private val pet = """
        {"name":"rex","age":3,"tag":"t","nick":"r","home":"kennel","weight":1.5,"state":"red","mood":"green",
         "maybeMood":"happy","laterMood":"sad","owner":$owner,"toys":["ball","bone"],"scores":{"a":1,"b":2},
         "anything":{"x":[1]}}
    """.trimIndent()

    // -----------------------------------------------------------------------------------------------------------------
    // Primitives and formats: the helpers every check uses.

    @Test
    fun aString() = assertAgree("String", String.serializer(), "\"a\"", check = ::admitsString)

    @Test
    fun anInt() = assertAgree("Int", Int.serializer(), "5") { value, _ -> admitsInt(value) }

    @Test
    fun aLong() = assertAgree("Long", Long.serializer(), "5") { value, _ -> admitsLong(value) }

    @Test
    fun aFloat() = assertAgree("Float", Float.serializer(), "1.5", check = ::admitsFloat)

    @Test
    fun aDouble() = assertAgree("Double", Double.serializer(), "1.5", check = ::admitsDouble)

    @Test
    fun aBoolean() = assertAgree("Boolean", Boolean.serializer(), "true") { value, _ -> admitsBoolean(value) }

    @Test
    fun aDateTime() = assertAgree("Instant", Instant.serializer(), "\"2024-01-02T03:04:05+01:00\"", check = ::admitsInstant)

    @Test
    fun aDate() = assertAgree("LocalDate", LocalDate.serializer(), "\"2024-02-29\"", check = ::admitsLocalDate)

    @Test
    fun aUuid() = assertAgree("Uuid", Uuid.serializer(), "\"123E4567-E89B-12D3-A456-426614174000\"", check = ::admitsUuid)

    @Test
    fun bytes() = assertAgree("ByteArray", ByteArraySerializer(), "[1,-128,127]", "[128]") { value, _ -> admitsByteArray(value) }

    @Test
    fun unit() = assertAgree("Unit", Unit.serializer(), "{}", check = ::admitsUnit)

    @Test
    fun aNullableValue() = assertAgree("String?", String.serializer().nullable, "\"a\"") { value, json ->
        value is JsonNull || admitsString(value, json)
    }

    // -----------------------------------------------------------------------------------------------------------------
    // Primitives and formats under a name of their own: a class around the value.

    @Test
    fun namedPrimitivesAndFormats() {
        assertAgree("Name", Name.serializer(), "\"a\"", check = ::admitsName)
        assertAgree("Count", Count.serializer(), "5", check = ::admitsCount)
        assertAgree("Total", Total.serializer(), "5", check = ::admitsTotal)
        assertAgree("Amount", Amount.serializer(), "1.5", check = ::admitsAmount)
        assertAgree("Fraction", Fraction.serializer(), "1.5", check = ::admitsFraction)
        assertAgree("Truth", Truth.serializer(), "true", check = ::admitsTruth)
        assertAgree("Moment", Moment.serializer(), "\"2024-01-02T03:04:05Z\"", check = ::admitsMoment)
        assertAgree("Day", Day.serializer(), "\"2024-01-02\"", check = ::admitsDay)
        assertAgree("Key", Key.serializer(), "\"123e4567-e89b-12d3-a456-426614174000\"", check = ::admitsKey)
        assertAgree("Blob", Blob.serializer(), "\"YQ==\"", check = ::admitsBlob)
        assertAgree("MaybeName", MaybeName.serializer(), "\"a\"", check = ::admitsMaybeName)
    }

    // -----------------------------------------------------------------------------------------------------------------
    // Enums.

    @Test
    fun anEnumOfStrings() {
        assertAgree("Color", Color.serializer(), "\"red\"", "\"green\"", check = ::admitsColor)
        // A member spelled `null` is read from the content of any primitive, also of `null`.
        assertAgree("Nully", Nully.serializer(), "\"null\"", "\"a\"", check = ::admitsNully)
        assertAgree("MaybeColor", MaybeColor.serializer(), "\"red\"", check = ::admitsMaybeColor)
        assertAgree("MaybeColor?", MaybeColor.serializer().nullable, "\"red\"") { value, json ->
            value is JsonNull || admitsMaybeColor(value, json)
        }
    }

    @Test
    fun anEnumOfIntegers() {
        assertAgree("Level", Level.serializer(), "1", "3", check = ::admitsLevel)
        assertAgree("Big", Big.serializer(), "1", "9007199254740993", check = ::admitsBig)
    }

    @Test
    fun anEnumOfNumbers() {
        assertAgree("Ratio", Ratio.serializer(), "0.5", "1", check = ::admitsRatio)
        assertAgree("Portion", Portion.serializer(), "0.5", "1", check = ::admitsPortion)
    }

    @Test
    fun anEnumOfBooleans() = assertAgree("Flag", Flag.serializer(), "true", check = ::admitsFlag)

    @Test
    fun anEnumOfJsonValues() = assertAgree("Loose", Loose.serializer(), "\"a\"", "1", "1.5", "true", check = ::admitsLoose)

    // -----------------------------------------------------------------------------------------------------------------
    // Objects, maps and arrays.

    @Test
    fun anObject() {
        assertAgree("Owner", Owner.serializer(), owner, check = ::admitsOwner)
        assertAgree(
            "Pet", Pet.serializer(), pet,
            """{"name":"rex","tag":null,"home":"h","state":"green","maybeMood":null}""",
            """{"name":"rex","tag":null,"nick":null,"home":"h","state":"green","mood":null,"maybeMood":null,"laterMood":null}""",
            check = ::admitsPet,
        )
        assertAgree("Pet?", Pet.serializer().nullable, pet) { value, json -> value is JsonNull || admitsPet(value, json) }
    }

    @Test
    fun anObjectWithoutProperties() = assertAgree("Empty", Empty.serializer(), "{}", check = ::admitsEmpty)

    @Test
    fun anObjectThatKeepsAnyOtherKey() =
        assertAgree("Open", Open.serializer(), """{"name":"x"}""", """{"name":"x","more":[1],"other":null}""", check = ::admitsOpen)

    @Test
    fun anObjectWhoseOtherKeysAreIntegers() =
        assertAgree("Counted", Counted.serializer(), """{"name":"x"}""", """{"name":"x","a":1,"b":2}""", "{}", check = ::admitsCounted)

    @Test
    fun aMap() = assertAgree("Labels", Labels.serializer(), """{"a":$owner,"b":$owner}""", "{}", check = ::admitsLabels)

    @Test
    fun anArray() {
        assertAgree("Pets", Pets.serializer(), "[$owner,$owner]", "[]", check = ::admitsPets)
        assertAgree("Rows", Rows.serializer(), """[["a",null],[],["b"]]""", check = ::admitsRows)
    }

    // -----------------------------------------------------------------------------------------------------------------
    // Unions and discriminated bases.

    @Test
    fun aUnionByTheKindOfTheValue() = assertAgree("Id", Id.serializer(), "\"a\"", "5", check = ::admitsId)

    @Test
    fun aUnionOfAnEnumAndAString() =
        assertAgree("OpenColor", OpenColor.serializer(), "\"red\"", "\"blue\"", check = ::admitsOpenColor)

    @Test
    fun aUnionByItsDiscriminator() = assertAgree(
        "Payment", Payment.serializer(), """{"type":"card","number":"n"}""", """{"type":"bank","iban":"i"}""",
        check = ::admitsPayment,
    )

    @Test
    fun aDiscriminatedBase() = assertAgree(
        "Animal", Animal.serializer(), """{"kind":"cat","meow":"m"}""", """{"kind":"dog","bark":"b"}""", """{"kind":"dog"}""",
        check = ::admitsAnimal,
    )

    // -----------------------------------------------------------------------------------------------------------------
    // One model of every kind in an object, and through the generated client.

    private val everything = """
        {"pet":$pet,"owner":$owner,"open":{"name":"x","more":1},"counted":{"name":"x","a":1},"empty":{},
         "labels":{"a":$owner},"pets":[$owner],"rows":[["a",null]],"blob":"YQ==","color":"red","nully":"a",
         "maybeColor":"green","level":2,"big":1,"ratio":0.5,"portion":1,"flag":true,"loose":1.5,"name":"n","count":1,
         "total":2,"amount":1.5,"fraction":0.5,"truth":false,"moment":"2024-01-02T03:04:05Z","day":"2024-01-02",
         "key":"123e4567-e89b-12d3-a456-426614174000","maybeName":"m","id":"i","openColor":"blue",
         "payment":{"type":"card","number":"n"},"animal":{"kind":"cat","meow":"m"}}
    """.trimIndent()

    @Test
    fun anObjectOfEveryKind() = assertAgree("Everything", Everything.serializer(), everything, "{}", check = ::admitsEverything)

    private fun api(body: String, json: Json) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json(json) }
        })

    /** Through the generated client: a response is read exactly when its check admits it, with the client's `Json`. */
    @Test
    fun theGeneratedClientReadsWhatTheCheckAdmits(): Unit = runBlocking {
        val bodies = listOf(
            everything,
            "{}",
            """{"pet":{"name":"rex"}}""",
            """{"owner":{"id":"seven"}}""",
            """{"color":"blue"}""",
            """{"level":4}""",
            """{"count":"1"}""",
            """{"name":1}""",
            """{"unknownKey":1}""",
            """{"animal":{"kind":"bird"}}""",
        )
        listOf("default" to Json, "Ktor's json()" to DefaultJson, "ignoreUnknownKeys" to Json { ignoreUnknownKeys = true })
            .forEach { [configuration, json] ->
                bodies.forEach { body ->
                    val reads = runCatching { api(body, json).everythings.get() }.isSuccess
                    assertEquals(admitsEverything(parse(body), json), reads, "[$configuration] $body")
                }
            }
        // No union uses a check yet: `Trigger` selects `Everything` by its keys, as before.
        assertEquals(
            Trigger.CaseEverything(Everything(owner = Owner(7))),
            api("""{"owner":{"id":7}}""", Json).triggers.get(),
        )
    }
}
