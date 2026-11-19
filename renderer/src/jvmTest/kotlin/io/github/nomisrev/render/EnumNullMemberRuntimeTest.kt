package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.nullable.`enum`.member.Api
import io.github.nomisrev.render.test.client.nullable.`enum`.member.Codes
import io.github.nomisrev.render.test.client.nullable.`enum`.member.Holder
import io.github.nomisrev.render.test.client.nullable.`enum`.member.MaybeCode
import io.github.nomisrev.render.test.client.nullable.`enum`.member.MaybeCodeOrCount
import io.github.nomisrev.render.test.client.nullable.`enum`.member.MaybeFlag
import io.github.nomisrev.render.test.client.nullable.`enum`.member.MaybeName
import io.github.nomisrev.render.test.client.nullable.`enum`.member.OpenStatus
import io.github.nomisrev.render.test.client.nullable.`enum`.member.Optional
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/**
 * Runtime check for the `client/nullable-enum-member` golden, with the default `Json` and Ktor's `json()`: an enum
 * with a `null` member reads and writes its members as what they are (the number `300`, the boolean `true`, the
 * string `"alpha"`), and the JSON `null` is the Kotlin `null` wherever the enum is used: a required, optional or
 * optional nullable property, an array item, a response body, through a `$ref`, and in a union.
 */
class EnumNullMemberRuntimeTest {
    private val requests = mutableListOf<String>()

    private fun api(body: String) =
        Api(HttpClient(MockEngine { request ->
            requests += request.url.toString()
            requests += request.body.toByteArray().decodeToString()
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private val values = Holder(
        code = MaybeCode.`300`,
        optionalCode = Optional.Value(MaybeCode.`600`),
        name = MaybeName.Alpha,
        flag = MaybeFlag.True,
        level = Holder.Level.`1`,
        optionalLevel = Optional.Value(Holder.OptionalLevel.`2`),
        nullableLevel = Optional.Value(Holder.NullableLevel.`1`),
        defaultLevel = Optional.Value(Holder.DefaultLevel.`2`),
        codes = listOf(MaybeCode.`300`, MaybeCode.`600`),
        status = Optional.Value(OpenStatus.OpenOrClosed.Open),
        onlyNull = Optional.Null,
    )

    private val valuesJson =
        """{"code":300,"optionalCode":600,"name":"alpha","flag":true,"level":1,"optionalLevel":2,""" +
            """"nullableLevel":1,"defaultLevel":2,"codes":[300,600],"status":"open","onlyNull":null}"""

    private val nulls = Holder(
        code = null,
        optionalCode = Optional.Null,
        name = null,
        flag = null,
        level = null,
        optionalLevel = Optional.Null,
        nullableLevel = Optional.Null,
        defaultLevel = Optional.Null,
        codes = listOf(null, MaybeCode.`300`),
        status = Optional.Null,
        onlyNull = Optional.Null,
    )

    private val nullsJson =
        """{"code":null,"optionalCode":null,"name":null,"flag":null,"level":null,"optionalLevel":null,""" +
            """"nullableLevel":null,"defaultLevel":null,"codes":[null,300],"status":null,"onlyNull":null}"""

    @Test
    fun theMembersAreTheirJsonTypesAndRoundTrip() {
        assertEquals(values, Json.decodeFromString<Holder>(valuesJson))
        assertEquals(valuesJson, Json.encodeToString(values))
    }

    @Test
    fun theJsonNullIsKotlinNullForEveryProperty() {
        assertEquals(nulls, Json.decodeFromString<Holder>(nullsJson))
        assertEquals(nullsJson, Json.encodeToString(nulls))
    }

    @Test
    fun anAbsentOptionalPropertyIsAbsentNotNull() {
        val absent = """{"code":null,"name":"beta","flag":true,"level":2,"codes":[]}"""
        val holder = Json.decodeFromString<Holder>(absent)
        assertEquals(Optional.Absent, holder.optionalCode)
        assertEquals(Optional.Absent, holder.optionalLevel)
        assertEquals(Optional.Absent, holder.nullableLevel)
        assertEquals(Optional.Absent, holder.defaultLevel)
        assertEquals(Optional.Absent, holder.status)
        assertEquals(Optional.Absent, holder.onlyNull)
        assertEquals(absent, Json.encodeToString(holder))
    }

    /** The string `"null"` is no member. A quoted number decodes as the `Long` it wraps does with this `Json`. */
    @Test
    fun theStringNullIsNoMember() {
        assertFailsWith<SerializationException> { Json.decodeFromString<MaybeCode>("\"null\"") }
        assertFailsWith<SerializationException> { Json.decodeFromString<MaybeCode>("601") }
        assertFailsWith<SerializationException> { Json.decodeFromString<MaybeName>("\"null\"") }
        assertFailsWith<SerializationException> { Json.decodeFromString<MaybeFlag>("\"null\"") }
        assertEquals(Json.decodeFromString<Long>("\"300\""), Json.decodeFromString<MaybeCode>("\"300\"").value)
    }

    @Test
    fun aResponseBodyOfTheEnumIsItsNumberOrNull(): Unit = runBlocking {
        assertEquals(MaybeCode.`300`, api("300").code.get())
        assertNull(api("null").code.get())
        assertEquals(listOf(null, MaybeCode.`600`), api("[null,600]").codes.get(code = MaybeCode.`300`))
    }

    @Test
    fun aQueryParameterIsTheTextOfTheMemberAndNullIsLeftOut(): Unit = runBlocking {
        api("[]").codes.get(code = MaybeCode.`600`, level = Codes.Get.Level.`2`)
        api("[]").codes.get(code = null)
        val urls = requests.filterIndexed { index, _ -> index % 2 == 0 }
        assertEquals(listOf("http://localhost/codes?code=600&level=2", "http://localhost/codes"), urls)
    }

    @Test
    fun aRequestBodySendsTheNumbersAndTheNulls(): Unit = runBlocking {
        assertEquals(values, api(valuesJson).holders.post(nulls))
        assertEquals(nullsJson, requests[1])
    }

    @Test
    fun aUnionCaseIsSelectedByTheNumbersAndNullIsKotlinNull(): Unit = runBlocking {
        assertEquals(MaybeCodeOrCount.CaseMaybeCode(MaybeCode.`600`), api("600").codeOrCount.get())
        assertEquals(MaybeCodeOrCount.CaseLong(5), api("5").codeOrCount.get())
        assertNull(api("null").codeOrCount.get())
        assertEquals("600", Json.encodeToString<MaybeCodeOrCount>(MaybeCodeOrCount.CaseMaybeCode(MaybeCode.`600`)))
        assertEquals("null", Json.encodeToString<MaybeCodeOrCount?>(null))
    }

    @Test
    fun anOpenEnumWithANullMemberReadsItsMembersOtherStringsAndNull() {
        val holder = { status: String -> Json.decodeFromString<Holder>("""{"code":300,"name":"alpha","flag":true,"level":1,"codes":[],"status":$status}""").status }
        assertEquals(Optional.Value(OpenStatus.OpenOrClosed.Closed), holder("\"closed\""))
        assertEquals(Optional.Value(OpenStatus.CaseString("pending")), holder("\"pending\""))
        assertEquals(Optional.Value(OpenStatus.CaseString("null")), holder("\"null\""))
        assertEquals(Optional.Null, holder("null"))
    }
}
