package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.decision.maps.Api
import io.github.nomisrev.render.test.client.union.decision.maps.Cat
import io.github.nomisrev.render.test.client.union.decision.maps.CatsOrDogs
import io.github.nomisrev.render.test.client.union.decision.maps.Color
import io.github.nomisrev.render.test.client.union.decision.maps.ColorsOrNames
import io.github.nomisrev.render.test.client.union.decision.maps.ConstantVariable
import io.github.nomisrev.render.test.client.union.decision.maps.Dog
import io.github.nomisrev.render.test.client.union.decision.maps.LabelsOrCounts
import io.github.nomisrev.render.test.client.union.decision.maps.MapVariable
import io.github.nomisrev.render.test.client.union.decision.maps.MaybeLabelsOrMaybeCounts
import io.github.nomisrev.render.test.client.union.decision.maps.Pet
import io.github.nomisrev.render.test.client.union.decision.maps.PetsOrTags
import io.github.nomisrev.render.test.client.union.decision.maps.QueryVariable
import io.github.nomisrev.render.test.client.union.decision.maps.UnionSerializationException
import io.github.nomisrev.render.test.client.union.decision.maps.Variable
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
 * Runtime check for the `client/union-decision-maps` golden, with the default `Json` and Ktor's `json()`: a union of
 * maps selects its case by the first value of the object, and that case decodes the whole object once. Before, each
 * case was tried in turn.
 */
class UnionDecisionMapsRuntimeTest {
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
    fun mapsAreToldApartByTheKindOfTheFirstValue(): Unit = runBlocking {
        assertEquals(LabelsOrCounts.CaseLongsMap(mapOf("a" to 1L)), api("{\"a\":1}").labelsOrCountss.get())
        assertDecodes<LabelsOrCounts>("{\"a\":\"x\",\"b\":\"y\"}", LabelsOrCounts.CaseStringsMap(mapOf("a" to "x", "b" to "y")))
        assertDecodes<LabelsOrCounts>("{\"a\":1,\"b\":2}", LabelsOrCounts.CaseLongsMap(mapOf("a" to 1L, "b" to 2L)))
        // Every case reads an empty object: the first declared.
        assertDecodes<LabelsOrCounts>("{}", LabelsOrCounts.CaseStringsMap(emptyMap()))
        // No case is tried: a malformed later value is the selected case's own error.
        assertCaseError<LabelsOrCounts>("{\"a\":1,\"b\":\"y\"}", "b")
        assertNoCase<LabelsOrCounts>("{\"a\":true}", "expected the first value to be a string or a number")
        assertNoCase<LabelsOrCounts>("[]", "expected an object")
    }

    @Test
    fun aMapOfObjectsNextToAMapOfStrings(): Unit = runBlocking {
        assertEquals(PetsOrTags.CasePetListMap(mapOf("a" to Pet("rex"))), api("{\"a\":{\"name\":\"rex\"}}").petsOrTagss.get())
        assertDecodes<PetsOrTags>("{\"a\":\"x\"}", PetsOrTags.CaseStringsMap(mapOf("a" to "x")))
        assertCaseError<PetsOrTags>("{\"a\":{}}", "name")
    }

    @Test
    fun mapsOfObjectsAreToldApartByAKeyOfTheFirstValue(): Unit = runBlocking {
        assertEquals(CatsOrDogs.CaseDogListMap(mapOf("a" to Dog(true))), api("{\"a\":{\"barks\":true}}").catsOrDogss.get())
        assertDecodes<CatsOrDogs>("{\"a\":{\"meows\":true}}", CatsOrDogs.CaseCatListMap(mapOf("a" to Cat(true))))
        assertNoCase<CatsOrDogs>("{\"a\":{}}", "expected the first value to have one of the keys [meows, barks]")
        assertNoCase<CatsOrDogs>("{\"a\":1}", "expected the first value to be an object")
    }

    /** `{"a": "red", "b": "blue"}` is the strings: every value must be a member of the enum for the enum values. */
    @Test
    fun aMapOfAnEnumWhenEveryValueIsAMember(): Unit = runBlocking {
        assertEquals(ColorsOrNames.CaseColorListMap(mapOf("a" to Color.Red)), api("{\"a\":\"red\"}").colorsOrNamess.get())
        assertDecodes<ColorsOrNames>(
            "{\"a\":\"red\",\"b\":\"green\"}",
            ColorsOrNames.CaseColorListMap(mapOf("a" to Color.Red, "b" to Color.Green)),
        )
        assertDecodes<ColorsOrNames>("{\"a\":\"red\",\"b\":\"blue\"}", ColorsOrNames.CaseStringsMap(mapOf("a" to "red", "b" to "blue")))
    }

    @Test
    fun nullValuesDecideNothing(): Unit = runBlocking {
        assertEquals(
            MaybeLabelsOrMaybeCounts.CaseLongsMap(mapOf("a" to null, "b" to 1L)),
            api("{\"a\":null,\"b\":1}").maybeLabelsOrMaybeCountss.get(),
        )
        assertDecodes<MaybeLabelsOrMaybeCounts>(
            "{\"a\":null,\"b\":\"x\"}",
            MaybeLabelsOrMaybeCounts.CaseStringsMap(mapOf("a" to null, "b" to "x")),
        )
        assertDecodes<MaybeLabelsOrMaybeCounts>("{\"a\":null}", MaybeLabelsOrMaybeCounts.CaseStringsMap(mapOf("a" to null)))
    }

    /** influxdata.com: `values` is an object, an array or a map. Each case was tried in turn before. */
    @Test
    fun aPropertyThatIsAMapInOneCase(): Unit = runBlocking {
        assertEquals(
            Variable.CaseMapVariable(MapVariable(mapOf("a" to "x"))),
            api("{\"values\":{\"a\":\"x\"}}").variables.get(),
        )
        assertDecodes<Variable>(
            "{\"values\":{\"query\":\"q\"}}",
            Variable.CaseQueryVariable(QueryVariable(QueryVariable.Values(query = "q"))),
        )
        assertDecodes<Variable>("{\"values\":[\"a\"]}", Variable.CaseConstantVariable(ConstantVariable(listOf("a"))))
        // An object without values is read alike by the two object cases: the first declared.
        assertDecodes<Variable>("{\"values\":{}}", Variable.CaseQueryVariable(QueryVariable(QueryVariable.Values())))
        assertNoCase<Variable>("{\"values\":{\"a\":1}}", "expected the first value of 'values' to be a string")
        assertCaseError<Variable>("{\"values\":{\"a\":\"x\",\"b\":2}}", "b")
    }
}
