package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.mixed.`enum`.component.Api
import io.github.nomisrev.render.test.client.mixed.`enum`.component.Holder
import io.github.nomisrev.render.test.client.mixed.`enum`.component.Loose
import io.github.nomisrev.render.test.client.mixed.`enum`.component.Optional
import io.github.nomisrev.render.test.client.mixed.`enum`.component.TS
import io.github.nomisrev.render.test.client.mixed.`enum`.component.U
import io.github.nomisrev.render.test.client.mixed.`enum`.component.oas30.Holder as Holder30
import io.github.nomisrev.render.test.client.mixed.`enum`.component.oas30.Loose as Loose30
import io.github.nomisrev.render.test.client.mixed.`enum`.component.oas30.Optional as Optional30
import io.github.nomisrev.render.test.client.mixed.`enum`.component.oas30.TS as TS30
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.JsonConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Runtime check for the `client/mixed-enum-component` and `client/mixed-enum-component-oas30` goldens, with the
 * default `Json` and Ktor's `json()`. `Loose` (`{enum: ["a", 1]}`) is an enum of its JSON values: only `"a"` and `1`
 * are read and written, anything else is rejected. `TS` (`{type: string, enum: ["a", ["x"]]}`) is a value class around
 * `String`. In `U: oneOf [Loose, integer]` a member of `Loose` is `Loose` and any other integer is the integer case.
 */
class UnrepresentableEnumComponentRuntimeTest {
    private fun roundTrip(json: String): Holder {
        val holder = Json.decodeFromString<Holder>(json)
        assertEquals(json, Json.encodeToString(holder))
        return holder
    }

    @Test
    fun propertiesArraysAndMapsAreTheMembers() {
        val holder = roundTrip(
            """{"loose":"a","requiredLoose":1,"nullableLoose":1,"list":["a",1],"map":{"k":1},"ts":"a"}"""
        )
        assertEquals(
            Holder(
                loose = Loose.A,
                requiredLoose = Loose.`1`,
                nullableLoose = Optional.Value(Loose.`1`),
                list = listOf(Loose.A, Loose.`1`),
                map = mapOf("k" to Loose.`1`),
                ts = TS("a"),
            ),
            holder,
        )
        assertEquals(Optional.Null, roundTrip("""{"requiredLoose":"a","nullableLoose":null}""").nullableLoose)
        for (outside in listOf("\"1\"", "[\"x\"]", "\"b\"", "2")) {
            assertFailsWith<SerializationException>(outside) { Json.decodeFromString<Holder>("""{"requiredLoose":$outside}""") }
        }
    }

    @Test
    fun aUnionReadsAMemberAsLooseAndAnyOtherIntegerAsTheIntegerCase() {
        assertEquals(U.CaseLoose(Loose.A), roundTrip("""{"requiredLoose":"a","u":"a"}""").u)
        assertEquals(U.CaseLoose(Loose.`1`), roundTrip("""{"requiredLoose":"a","u":1}""").u)
        assertEquals(U.CaseLong(2), roundTrip("""{"requiredLoose":"a","u":2}""").u)
        assertFailsWith<SerializationException> { Json.decodeFromString<Holder>("""{"requiredLoose":"a","u":1.5}""") }
        assertFailsWith<SerializationException> { Json.decodeFromString<Holder>("""{"requiredLoose":"a","u":["x"]}""") }
    }

    @Test
    fun requestAndResponseBodiesAndParameters(): Unit = runBlocking {
        val sent = mutableListOf<String>()
        val responses = ArrayDeque(listOf("\"a\"", "1", "{\"other\":true}"))
        val api = Api(HttpClient(MockEngine { request ->
            sent += "${request.url.encodedPath}?${request.url.encodedQuery}|${request.headers["X-Ts"]}|" +
                "${request.headers[HttpHeaders.Cookie]}|${request.body.toByteArray().decodeToString()}"
            val body = responses.removeFirstOrNull()
            if (body == null) respond("", HttpStatusCode.NoContent)
            else respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json() } })

        assertEquals(Loose.A, api.values.post(Loose.`1`, q = Loose.A, xTs = "a"))
        assertEquals(Loose.`1`, api.values.post(Loose.A, q = Loose.`1`))
        assertFailsWith<JsonConvertException> { api.values.post(Loose.A) }
        api.items.a.ts("x y").get(cLoose = Loose.`1`, cTs = "a")
        api.items._1.ts("a").get()
        assertEquals(
            listOf(
                "/values?q=a|a|null|1",
                "/values?q=1|null|null|\"a\"",
                "/values?|null|null|\"a\"",
                "/items/a/x%20y?|null|cLoose=1; cTs=a|",
                "/items/1/a?|null|null|",
            ),
            sent,
        )
    }

    @Test
    fun theOas30NullableReferenceIsTheNullableEnum() {
        val json = """{"nullableLoose":1,"requiredNullableLoose":null,"nullableTs":"a"}"""
        val holder = Json.decodeFromString<Holder30>(json)
        assertEquals(
            Holder30(
                nullableLoose = Optional30.Value(Loose30.`1`),
                requiredNullableLoose = null,
                nullableTs = Optional30.Value(TS30("a")),
            ),
            holder,
        )
        assertEquals(json, Json.encodeToString(holder))
        val nulls = Json.decodeFromString<Holder30>("""{"nullableLoose":null,"requiredNullableLoose":"a","nullableTs":null}""")
        assertEquals(Holder30(Optional30.Null, Loose30.A, Optional30.Null), nulls)
        assertFailsWith<SerializationException> { Json.decodeFromString<Holder30>("""{"requiredNullableLoose":"1"}""") }
    }
}
