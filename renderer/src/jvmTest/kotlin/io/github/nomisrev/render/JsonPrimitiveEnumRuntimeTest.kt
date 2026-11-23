package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.json.primitive.`enum`.Api
import io.github.nomisrev.render.test.client.json.primitive.`enum`.ByInteger
import io.github.nomisrev.render.test.client.json.primitive.`enum`.ByString
import io.github.nomisrev.render.test.client.json.primitive.`enum`.Fields
import io.github.nomisrev.render.test.client.json.primitive.`enum`.Holder
import io.github.nomisrev.render.test.client.json.primitive.`enum`.Mixed
import io.github.nomisrev.render.test.client.json.primitive.`enum`.Optional
import io.github.nomisrev.render.test.client.json.primitive.`enum`.Pair
import io.github.nomisrev.render.test.client.json.primitive.`enum`.Sends
import io.github.nomisrev.render.test.client.json.primitive.`enum`.Switch
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/json-primitive-enum` golden, with the default `Json` and Ktor's `json()`: an enum
 * without a `type` whose members are of different JSON types reads and writes each member as the JSON value it is.
 */
class JsonPrimitiveEnumRuntimeTest {
    private fun decode(json: String): Mixed = Json.decodeFromString(Mixed.serializer(), json)
    private fun encode(value: Mixed): String = Json.encodeToString(Mixed.serializer(), value)

    /** The required properties with a default, at their defaults. */
    private val D = """"byNumber":1,"byText":"1","byFlag":true"""

    @Test
    fun eachMemberIsReadAndWrittenAsItsJsonValue() {
        val members = mapOf(
            Mixed.A to "\"a\"",
            Mixed.`1String` to "\"1\"",
            Mixed.`1` to "1",
            Mixed.`15` to "1.5",
            Mixed.True to "true",
            Mixed.TrueString to "\"true\"",
        )
        assertEquals(Mixed.entries.toSet(), members.keys)
        members.forEach { [member, json] ->
            assertEquals(json, encode(member))
            assertEquals(member, decode(json))
        }
        assertEquals(JsonPrimitive(1), Mixed.`1`.value)
        assertEquals(JsonPrimitive("1"), Mixed.`1String`.value)
    }

    @Test
    fun aNumberIsItsValueWhateverTheSpellingAndAStringIsNoNumber() {
        assertEquals(Mixed.`1`, decode("1.0"))
        assertEquals(Mixed.`1`, decode("1e0"))
        assertEquals(Mixed.`15`, decode("1.50"))
        assertEquals(Mixed.`15`, decode("15e-1"))
        assertEquals(Mixed.`1String`, decode("\"1\""))
        assertFailsWith<SerializationException> { decode("\"1.0\"") }
        assertFailsWith<SerializationException> { decode("\"1.5\"") }
        // `true` is only the boolean, `"true"` only the string.
        assertEquals(Mixed.True, decode("true"))
        assertEquals(Mixed.TrueString, decode("\"true\""))
    }

    @Test
    fun aValueThatIsNoMemberIsRejectedNamingTheEnumAndItsMembers() {
        for (json in listOf("\"b\"", "2", "false", "null", "[\"a\"]", "{}", "\"A\"")) {
            val e = assertFailsWith<SerializationException>(json) { decode(json) }
            assertTrue("Mixed has no member with value" in e.message.orEmpty(), e.message)
            assertTrue("\"a\", \"1\", 1, 1.5, true, \"true\"" in e.message.orEmpty(), e.message)
        }
    }

    @Test
    fun aNullMemberMakesTheEnumNullable() {
        val holder = Json.decodeFromString<Holder>("""{$D,"required":"a","switch":null}""")
        assertEquals(Optional.Null, holder.switch)
        assertEquals(Optional.Absent, Json.decodeFromString<Holder>("""{$D,"required":"a"}""").switch)
        assertEquals(Optional.Value(Switch.`0`), Json.decodeFromString<Holder>("""{$D,"required":"a","switch":0}""").switch)
        assertEquals(Optional.Value(Switch.On), Json.decodeFromString<Holder>("""{$D,"required":"a","switch":"on"}""").switch)
        assertFailsWith<SerializationException> { Json.decodeFromString<Holder>("""{$D,"required":"a","switch":"0"}""") }
    }

    @Test
    fun propertiesArraysMapsAndDefaults() {
        val json = """{"mixed":1,"required":"1","list":["a",1,"true",true,1.5],"map":{"k":"1","l":1},""" +
            """"switch":"off","byNumber":"a","byText":1,"byFlag":1}"""
        val holder = Json.decodeFromString<Holder>(json)
        assertEquals(
            Holder(
                mixed = Mixed.`1`,
                required = Mixed.`1String`,
                list = listOf(Mixed.A, Mixed.`1`, Mixed.TrueString, Mixed.True, Mixed.`15`),
                map = mapOf("k" to Mixed.`1String`, "l" to Mixed.`1`),
                switch = Optional.Value(Switch.Off),
                byNumber = Holder.ByNumber.A,
                byText = Holder.ByText.`1`,
                byFlag = Holder.ByFlag.`1`,
            ),
            holder,
        )
        assertEquals(json, Json.encodeToString(Holder.serializer(), holder))
        // `default: 1`, `default: "1"`, `default: true` are the members of that JSON type, written as such.
        val defaults = Holder(required = Mixed.A)
        assertEquals(Holder.ByNumber.`1`, defaults.byNumber)
        assertEquals(Holder.ByText.`1String`, defaults.byText)
        assertEquals(Holder.ByFlag.True, defaults.byFlag)
        assertEquals(
            """{"required":"a","byNumber":1,"byText":"1","byFlag":true}""",
            Json.encodeToString(Holder.serializer(), defaults),
        )
    }

    @Test
    fun aUnionWithAnIntegerSelectsTheEnumForItsMembersAndTheIntegerOtherwise() {
        fun u(json: String): ByInteger? = Json.decodeFromString<Holder>("""{$D,"required":"a","byInteger":$json}""").byInteger
        assertEquals(ByInteger.CaseMixed(Mixed.`1`), u("1"))
        assertEquals(ByInteger.CaseMixed(Mixed.`1`), u("1.0"))
        assertEquals(ByInteger.CaseMixed(Mixed.`15`), u("1.5"))
        assertEquals(ByInteger.CaseMixed(Mixed.`1String`), u("\"1\""))
        assertEquals(ByInteger.CaseMixed(Mixed.True), u("true"))
        assertEquals(ByInteger.CaseLong(2), u("2"))
        assertFailsWith<SerializationException> { u("\"b\"") }
        assertFailsWith<SerializationException> { u("false") }
        assertFailsWith<SerializationException> { u("2.5") }
        val holder = Holder(required = Mixed.A, byInteger = ByInteger.CaseMixed(Mixed.`1String`))
        assertEquals(
            """{"required":"a","byNumber":1,"byText":"1","byFlag":true,"byInteger":"1"}""",
            Json.encodeToString(Holder.serializer(), holder),
        )
    }

    @Test
    fun aUnionWithAStringSelectsTheEnumForItsMembersAndTheStringOtherwise() {
        fun u(json: String): ByString? = Json.decodeFromString<Holder>("""{$D,"required":"a","byString":$json}""").byString
        assertEquals(ByString.CasePair(Pair.X), u("\"x\""))
        assertEquals(ByString.CasePair(Pair.`2`), u("2"))
        assertEquals(ByString.CaseString("2"), u("\"2\""))
        assertEquals(ByString.CaseString("y"), u("\"y\""))
        assertFailsWith<SerializationException> { u("3") }
        assertFailsWith<SerializationException> { u("true") }
    }

    private val requests = mutableListOf<HttpRequestData>()
    private val bodies = mutableListOf<String>()
    private val responses = ArrayDeque<String>()

    private val api = Api(HttpClient(MockEngine { request ->
        requests += request
        bodies += request.body.toByteArray().decodeToString()
        val body = responses.removeFirstOrNull()
        if (body == null) respond("", HttpStatusCode.NoContent)
        else respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
    }) { install(ContentNegotiation) { json() } })

    @Test
    fun requestAndResponseBodies(): Unit = runBlocking {
        responses += listOf("1", "\"1\"", "true")
        assertEquals(Mixed.`1`, api.sends.fast.post(Mixed.`1String`))
        assertEquals(Mixed.`1String`, api.sends.fast.post(Mixed.`1`))
        assertEquals(Mixed.True, api.sends.fast.post(Mixed.TrueString))
        assertEquals(listOf("\"1\"", "1", "\"true\""), bodies)

        responses += """{"required":1,"list":[true],"byNumber":1,"byText":"1","byFlag":true}"""
        val holder = api.holders.post(Holder(required = Mixed.`15`, map = mapOf("k" to Mixed.TrueString)))
        assertEquals(Holder(required = Mixed.`1`, list = listOf(Mixed.True)), holder)
        // Ktor's `json()` encodes defaults.
        assertEquals(
            """{"required":1.5,"map":{"k":"true"},"byNumber":1,"byText":"1","byFlag":true}""",
            bodies.last(),
        )
    }

    @Test
    fun parametersAreTheTextOfTheMember(): Unit = runBlocking {
        responses += listOf("\"a\"", "\"a\"", "\"a\"")
        api.sends.fast.post(Mixed.A, q = Mixed.`1String`, xMixed = Mixed.True, c = Mixed.`15`)
        val first = requests.last()
        assertEquals("/sends/fast", first.url.encodedPath)
        assertEquals("q=1&d=1", first.url.encodedQuery)
        assertEquals("true", first.headers["X-Mixed"])
        assertEquals("c=1.5", first.headers[HttpHeaders.Cookie])

        api.sends._1.post(Mixed.A, q = Mixed.TrueString, d = Sends.Mode.Post.D.A, xMixed = Mixed.A, c = Mixed.`1`)
        val second = requests.last()
        assertEquals("/sends/1", second.url.encodedPath)
        assertEquals("q=true&d=a", second.url.encodedQuery)
        assertEquals("a", second.headers["X-Mixed"])
        assertEquals("c=1", second.headers[HttpHeaders.Cookie])

        api.sends.fast.post(Mixed.A, d = null)
        assertEquals("", requests.last().url.encodedQuery)
    }

    @Test
    fun aFormFieldIsTheTextOfTheMember(): Unit = runBlocking {
        api.fields.post(Fields.Post.Body.Flag.True)
        api.fields.post(Fields.Post.Body.Flag.X)
        api.fields.post(Fields.Post.Body.Flag.`0`)
        assertEquals(listOf("flag=true", "flag=x", "flag=0"), bodies)
    }

    @Test
    fun theDefaultJsonOfKtorReadsTheMembers(): Unit = runBlocking {
        // Ktor's `json()` is lenient (`isLenient = true`): a value is still only a member of its own JSON type.
        responses += listOf("1.0", "\"true\"")
        assertEquals(Mixed.`1`, api.sends.fast.post(Mixed.A))
        assertEquals(Mixed.TrueString, api.sends.fast.post(Mixed.A))
    }
}
