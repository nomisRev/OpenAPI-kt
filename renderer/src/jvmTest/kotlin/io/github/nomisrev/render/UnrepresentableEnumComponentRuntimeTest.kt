package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.mixed.`enum`.component.Api
import io.github.nomisrev.render.test.client.mixed.`enum`.component.Holder
import io.github.nomisrev.render.test.client.mixed.`enum`.component.Loose
import io.github.nomisrev.render.test.client.mixed.`enum`.component.Optional
import io.github.nomisrev.render.test.client.mixed.`enum`.component.TS
import io.github.nomisrev.render.test.client.mixed.`enum`.component.U
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/mixed-enum-component` golden, with the default `Json` and Ktor's `json()`. `Loose`
 * (`{enum: ["a", 1]}`) is a value class around `JsonElement`: `"a"` and `1` are read and written as they are, and so
 * is a value outside the list, which is JSON. `TS` (`{type: string, enum: ["a", ["x"]]}`) is a value class around
 * `String`. In `U: oneOf [Loose, integer]` an integer is the integer case and anything else is `Loose`.
 */
class UnrepresentableEnumComponentRuntimeTest {
    private val a = Loose(JsonPrimitive("a"))
    private val one = Loose(JsonPrimitive(1))
    private val outside = Loose(JsonArray(listOf(JsonPrimitive("x"))))

    private fun roundTrip(json: String): Holder {
        val holder = Json.decodeFromString<Holder>(json)
        assertEquals(json, Json.encodeToString(holder))
        return holder
    }

    @Test
    fun propertiesArraysAndMapsKeepTheJsonValue() {
        val holder = roundTrip(
            """{"loose":"a","requiredLoose":1,"nullableLoose":["x"],"list":["a",1,["x"]],"map":{"k":1},"ts":"a"}"""
        )
        assertEquals(
            Holder(
                loose = a,
                requiredLoose = one,
                nullableLoose = Optional.Value(outside),
                list = listOf(a, one, outside),
                map = mapOf("k" to one),
                ts = TS("a"),
            ),
            holder,
        )
        assertEquals(Optional.Null, roundTrip("""{"requiredLoose":"a","nullableLoose":null}""").nullableLoose)
    }

    @Test
    fun aUnionReadsAnIntegerAsTheIntegerCaseAndAnythingElseAsLoose() {
        assertEquals(U.CaseLoose(a), roundTrip("""{"requiredLoose":"a","u":"a"}""").u)
        assertEquals(U.CaseLong(1), roundTrip("""{"requiredLoose":"a","u":1}""").u)
        assertEquals(U.CaseLoose(Loose(JsonPrimitive(1.5))), roundTrip("""{"requiredLoose":"a","u":1.5}""").u)
        assertEquals(U.CaseLoose(outside), roundTrip("""{"requiredLoose":"a","u":["x"]}""").u)
    }

    @Test
    fun requestAndResponseBodiesAndParameters(): Unit = runBlocking {
        val sent = mutableListOf<String>()
        val responses = ArrayDeque(listOf("\"a\"", "1", "{\"other\":true}"))
        val api = Api(HttpClient(MockEngine { request ->
            sent += "${request.url.encodedQuery}|${request.headers["X-Ts"]}|${request.body.toByteArray().decodeToString()}"
            respond(responses.removeFirst(), headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json() } })

        assertEquals(a, api.values.post(one, q = JsonPrimitive("a"), xTs = "a"))
        assertEquals(one, api.values.post(a, q = JsonPrimitive(1)))
        val other = Loose(Json.parseToJsonElement("{\"other\":true}"))
        assertEquals(other, api.values.post(outside))
        assertEquals(listOf("q=a|a|1", "q=1|null|\"a\"", "|null|[\"x\"]"), sent)
    }
}
