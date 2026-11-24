package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.Api
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.Code
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.CodeForms
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.DeclaredCode
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.DeclaredName
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.Fields
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.Forms
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.Holder
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.Name
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.NullableCode
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.NullableName
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.Optional
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.PlainCode
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.PlainName
import io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30.Search
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.http.parseUrlEncodedParameters
import io.ktor.util.flattenEntries
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Runtime check for the OpenAPI 3.0 golden `client/nullable-enum-member-oas30`. An enum with a `null` member, with or
 * without `nullable: true`, and through `allOf: [{$ref}], nullable: true`, reads and writes its numbers and strings
 * and the JSON `null`; under every `Json` configuration it behaves exactly as the same enum declared `nullable: true`
 * without the member (`Declared*`); and every kind of parameter sends a member as its wire value and leaves out `null`.
 */
class EnumNullMemberOas30RuntimeTest {
    private val values = Holder(
        code = Code.`300`,
        nullableCode = NullableCode.`600`,
        declaredCode = DeclaredCode.`300`,
        name = Name.Alpha,
        nullableName = NullableName.Beta,
        declaredName = DeclaredName.Alpha,
        optionalCode = Optional.Value(Code.`600`),
        optionalDeclaredCode = Optional.Value(DeclaredCode.`600`),
        optionalName = Optional.Value(Name.Beta),
        optionalDeclaredName = Optional.Value(DeclaredName.Beta),
        wrappedCode = Code.`300`,
        wrappedPlainCode = PlainCode.`600`,
        defaultLevel = Optional.Value(Holder.DefaultLevel.`2`),
        defaultDeclaredLevel = Optional.Value(Holder.DefaultDeclaredLevel.`1`),
    )

    private val valuesJson =
        """{"code":300,"nullableCode":600,"declaredCode":300,"name":"alpha","nullableName":"beta",""" +
            """"declaredName":"alpha","optionalCode":600,"optionalDeclaredCode":600,"optionalName":"beta",""" +
            """"optionalDeclaredName":"beta","wrappedCode":300,"wrappedPlainCode":600,"defaultLevel":2,""" +
            """"defaultDeclaredLevel":1}"""

    private val nulls = Holder(
        code = null, nullableCode = null, declaredCode = null, name = null, nullableName = null, declaredName = null,
        optionalCode = Optional.Null, optionalDeclaredCode = Optional.Null,
        optionalName = Optional.Null, optionalDeclaredName = Optional.Null,
        wrappedCode = null, wrappedPlainCode = null,
        defaultLevel = Optional.Null, defaultDeclaredLevel = Optional.Null,
    )

    private val nullsJson =
        """{"code":null,"nullableCode":null,"declaredCode":null,"name":null,"nullableName":null,""" +
            """"declaredName":null,"optionalCode":null,"optionalDeclaredCode":null,"optionalName":null,""" +
            """"optionalDeclaredName":null,"wrappedCode":null,"wrappedPlainCode":null,"defaultLevel":null,""" +
            """"defaultDeclaredLevel":null}"""

    private val absent = Holder(
        code = null, nullableCode = null, declaredCode = null, name = null, nullableName = null, declaredName = null,
        wrappedCode = null, wrappedPlainCode = null,
    )

    private val absentJson =
        """{"code":null,"nullableCode":null,"declaredCode":null,"name":null,"nullableName":null,""" +
            """"declaredName":null,"wrappedCode":null,"wrappedPlainCode":null}"""

    @Test
    fun numbersStringsAndNullRoundTripInA30Document() {
        listOf(values to valuesJson, nulls to nullsJson, absent to absentJson).forEach { [holder, json] ->
            assertEquals(holder, Json.decodeFromString<Holder>(json))
            assertEquals(json, Json.encodeToString(holder))
        }
    }

    // ---- Json configurations ----

    private val configurations: Map<String, Json> = mapOf(
        "default" to Json,
        "explicitNulls = false" to Json { explicitNulls = false },
        "isLenient = true" to Json { isLenient = true },
        "ignoreUnknownKeys = true" to Json { ignoreUnknownKeys = true },
        "coerceInputValues = true" to Json { coerceInputValues = true },
        "decodeEnumsCaseInsensitive = true" to Json { decodeEnumsCaseInsensitive = true },
        "coerceInputValues = true, explicitNulls = false" to Json { coerceInputValues = true; explicitNulls = false },
    )

    /** Each property with a `null` member, next to the same property of the declared-nullable enum. */
    private val pairs = listOf(
        "code" to "declaredCode",
        "nullableCode" to "declaredCode",
        "wrappedCode" to "wrappedPlainCode",
        "name" to "declaredName",
        "nullableName" to "declaredName",
        "optionalCode" to "optionalDeclaredCode",
        "optionalName" to "optionalDeclaredName",
        "defaultLevel" to "defaultDeclaredLevel",
    )

    private val probes = listOf("null", "300", "601", "\"300\"", "\"null\"", "\"alpha\"", "\"gamma\"", "\"ALPHA\"", "1", "3", null)

    /** [valuesJson] with [key] set to the JSON [value], or without [key] when [value] is `null`. */
    private fun payload(key: String, value: String?): String {
        val fields = Json.parseToJsonElement(valuesJson).jsonObject.toMutableMap()
        if (value == null) fields.remove(key) else fields[key] = Json.parseToJsonElement(value)
        return JsonObject(fields).toString()
    }

    /** What decoding gives for [key]: its value with the enum's class name removed, or the exception class. */
    private fun outcome(json: Json, key: String, value: String?): String =
        runCatching { json.decodeFromString<Holder>(payload(key, value)) }.fold(
            { holder ->
                "${Holder::class.java.getDeclaredField(key).apply { isAccessible = true }.get(holder)}"
            },
            { "${it::class.simpleName}" },
        )

    @Test
    fun underEveryJsonConfigurationTheNullMemberEnumDecodesAsTheDeclaredNullableEnum() {
        val differences = configurations.flatMap { [label, json] ->
            pairs.flatMap { [withMember, declared] ->
                probes.mapNotNull { value ->
                    val a = outcome(json, withMember, value)
                    val b = outcome(json, declared, value)
                    "$label, $withMember / $declared = $value: $a / $b".takeIf { a != b }
                }
            }
        }
        assertEquals(emptyList(), differences)
    }

    @Test
    fun underEveryJsonConfigurationTheNullMemberEnumEncodesAsTheDeclaredNullableEnumAndReadsBack() {
        configurations.forEach { [label, json] ->
            listOf(values, nulls, absent).forEach { holder ->
                val wire = json.encodeToString(holder)
                assertEquals(holder, json.decodeFromString<Holder>(wire), "$label: $wire")
                if (holder == values) return@forEach // its pairs hold different members on purpose
                val fields = Json.parseToJsonElement(wire).jsonObject
                pairs.forEach { [withMember, declared] ->
                    assertEquals(fields[declared]?.let { "$it" }, fields[withMember]?.let { "$it" }, "$label: $wire")
                }
            }
        }
    }

    @Test
    fun explicitNullsFalseLeavesOutNullRequiredPropertiesAndReadsTheirAbsenceAsNull() {
        val json = Json { explicitNulls = false }
        // A required nullable property that is null is not written; Optional.Null is still written as null.
        assertEquals(
            """{"optionalCode":null,"optionalDeclaredCode":null,"optionalName":null,"optionalDeclaredName":null,""" +
                """"defaultLevel":null,"defaultDeclaredLevel":null}""",
            json.encodeToString(nulls),
        )
        assertEquals("{}", json.encodeToString(absent))
        assertEquals(absent, json.decodeFromString<Holder>("{}"))
        // The default Json requires the key.
        assertFailsWith<SerializationException> { Json.decodeFromString<Holder>("{}") }
    }

    @Test
    fun coerceInputValuesKeepsNullAndCoercesOnlyAnUnknownStringMember() {
        val json = Json { coerceInputValues = true }
        assertEquals("null", outcome(json, "code", "null"))
        assertEquals("Null", outcome(json, "optionalCode", "null"))
        assertEquals("Null", outcome(json, "defaultLevel", "null"))
        // A string enum that is no member is coerced to the property's default: an optional property becomes absent.
        assertEquals("Absent", outcome(json, "optionalName", "\"gamma\""))
        assertEquals("Absent", outcome(json, "optionalName", "\"null\""))
        // A required property has no default: not coerced. With explicitNulls = false it is coerced to null.
        assertEquals("SerializationException", outcome(json, "name", "\"gamma\""))
        assertEquals("null", outcome(Json { coerceInputValues = true; explicitNulls = false }, "name", "\"gamma\""))
        // An integer enum is a number, not an enum, to kotlinx.serialization: an unknown number is never coerced.
        assertEquals("SerializationException", outcome(json, "code", "601"))
        assertEquals("SerializationException", outcome(json, "optionalCode", "601"))
        assertEquals("SerializationException", outcome(json, "defaultLevel", "3"))
    }

    @Test
    fun caseInsensitiveEnumsApplyToStringEnumsOnly() {
        val json = Json { decodeEnumsCaseInsensitive = true }
        assertEquals("Alpha", outcome(json, "name", "\"ALPHA\""))
        assertEquals("Value(value=Alpha)", outcome(json, "optionalName", "\"ALPHA\""))
        assertEquals("SerializationException", outcome(Json, "name", "\"ALPHA\""))
    }

    @Test
    fun aQuotedNumberIsReadAsTheNumberAndTheStringNullIsNoMember() {
        configurations.values.forEach { json ->
            assertEquals("300", outcome(json, "code", "\"300\""))
            assertTrue(outcome(json, "code", "\"null\"").endsWith("Exception"))
            assertTrue(outcome(json, "name", "\"null\"").let { it.endsWith("Exception") || it == "null" })
        }
    }

    // ---- Ktor `json()` through the client ----

    private val requests = mutableListOf<HttpRequestData>()

    private fun api(body: String = "", status: HttpStatusCode = HttpStatusCode.NoContent) =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private suspend fun sentBody(): String = requests.last().body.toByteArray().decodeToString()

    @Test
    fun ktorJsonDefaultsSendAndReceiveTheNumbersStringsAndNulls(): Unit = runBlocking {
        listOf(values to valuesJson, nulls to nullsJson, absent to absentJson).forEach { [holder, json] ->
            assertEquals(holder, api(json, HttpStatusCode.OK).holders.post(holder))
            // Ktor's json() encodes defaults, but an absent optional property stays absent.
            assertEquals(Json.parseToJsonElement(json), Json.parseToJsonElement(sentBody()))
        }
    }

    // ---- Parameters ----

    @Test
    fun aPathParameterIsOneSegmentPerMemberAndNullHasNone(): Unit = runBlocking {
        api().items._300.get()
        api().items._600.get()
        api().labels.label("a b").codes._1.get()
        assertEquals(
            listOf("/items/300", "/items/600", "/labels/a%20b/codes/1"),
            requests.map { it.url.encodedPath },
        )
    }

    @Test
    fun queryHeaderAndCookieParametersSendTheWireValueAndLeaveOutNull(): Unit = runBlocking {
        api().search.get(
            code = Code.`300`,
            name = Name.Alpha,
            declared = DeclaredCode.`600`,
            level = Search.Get.Level.`2`,
            kind = Search.Get.Kind.A,
            xCode = Code.`600`,
            xKind = Search.Get.XKind.B,
            xDeclared = DeclaredCode.`300`,
            session = Code.`300`,
        )
        val sent = requests.single()
        assertEquals("code=300&name=alpha&declared=600&level=2&kind=a", sent.url.encodedQuery)
        assertEquals("600", sent.headers["X-Code"])
        assertEquals("b", sent.headers["X-Kind"])
        assertEquals("300", sent.headers["X-Declared"])
        assertEquals("session=300", sent.headers[HttpHeaders.Cookie])

        api().search.get(code = null)
        val empty = requests.last()
        assertEquals("", empty.url.encodedQuery)
        assertEquals(null, empty.headers["X-Code"])
        assertEquals(null, empty.headers[HttpHeaders.Cookie])
    }

    /** An array of an enum with a `null` member is `List<Code?>`: its members are sent, a `null` item is left out. */
    @Test
    fun aQueryArrayAndAFormArrayFieldOfTheEnumSendTheirMembersAndLeaveOutNull(): Unit = runBlocking {
        api().search.get(
            code = null,
            codes = listOf(Code.`300`, null, Code.`600`),
            levels = listOf(null, Search.Get.Levels.`2`),
        )
        assertEquals("codes=300&codes=600&levels=2", requests.last().url.encodedQuery)
        api().search.get(code = null, codes = listOf(null))
        assertEquals("", requests.last().url.encodedQuery)
        api().codeForms.post(
            codes = listOf(Code.`300`, null, Code.`600`),
            levels = listOf(null, CodeForms.Post.Body.Levels.`1`),
        )
        assertEquals(
            listOf("codes" to "300", "codes" to "600", "levels" to "1"),
            sentBody().parseUrlEncodedParameters().flattenEntries(),
        )
    }

    @Test
    fun aFormFieldSendsTheWireValueAndLeavesOutNull(): Unit = runBlocking {
        api().forms.post(
            code = Code.`300`,
            requiredDeclared = DeclaredCode.`600`,
            declared = DeclaredCode.`300`,
            name = Name.Beta,
            declaredName = DeclaredName.Alpha,
            plainName = PlainName.Beta,
            level = Forms.Post.Body.Level.`1`,
            kind = Forms.Post.Body.Kind.B,
        )
        assertEquals(
            listOf(
                "code" to "300", "requiredDeclared" to "600", "declared" to "300", "name" to "beta",
                "declaredName" to "alpha", "plainName" to "beta", "level" to "1", "kind" to "b",
            ),
            sentBody().parseUrlEncodedParameters().flattenEntries(),
        )
        api().forms.post(code = null, requiredDeclared = null)
        assertEquals("", sentBody())
    }

    /**
     * A multipart part of a `$ref` is its JSON text, an inline enum its wire value; a required nullable `$ref` that is
     * `null` sends no part (`issues/multipart-field-required-nullable.md`; it was sent as the text `null`). The first
     * is so for the enum declared nullable without a `null` member too (reported, not fixed
     * here): the `$ref` string enum part is `"beta"` with quotes, while the inline one is `b`.
     */
    @Test
    fun aMultipartPartIsTheJsonOfARefAndTheWireValueOfAnInlineEnum(): Unit = runBlocking {
        api().uploads.post(
            code = Code.`300`,
            requiredDeclared = DeclaredCode.`600`,
            name = Name.Beta,
            declaredName = DeclaredName.Beta,
            plainName = PlainName.Alpha,
            level = Fields.Level.`2`,
            kind = Fields.Kind.B,
        )
        val parts = multipartParts(sentBody())
        assertEquals(
            listOf(
                "code" to "300", "requiredDeclared" to "600", "name" to "\"beta\"", "declaredName" to "\"beta\"",
                "plainName" to "\"alpha\"", "level" to "2", "kind" to "b",
            ),
            parts,
        )
        api().uploads.post(code = null, requiredDeclared = null)
        assertEquals(emptyList(), multipartParts(sentBody()))
    }

    /** The `name` and the text of each part of a `multipart/form-data` body. */
    private fun multipartParts(body: String): List<Pair<String, String>> =
        Regex("""name="?([^"\r\n;]+)"?[^\r\n]*\r\n(?:[^\r\n]+\r\n)*\r\n(.*?)\r\n--""", RegexOption.DOT_MATCHES_ALL)
            .findAll(body)
            .map { it.groupValues[1] to it.groupValues[2] }
            .toList()
}
