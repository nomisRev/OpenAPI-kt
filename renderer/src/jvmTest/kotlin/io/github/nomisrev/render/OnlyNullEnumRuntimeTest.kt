package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.drf.`enum`.branches.Api
import io.github.nomisrev.render.test.client.drf.`enum`.branches.BlankEnum
import io.github.nomisrev.render.test.client.drf.`enum`.branches.Holder
import io.github.nomisrev.render.test.client.drf.`enum`.branches.Optional
import io.github.nomisrev.render.test.client.drf.`enum`.branches.SourceEnum
import io.github.nomisrev.render.test.client.drf.`enum`.branches.UnionSerializationException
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
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Runtime check for the `client/drf-enum-branches` golden, with the default `Json` and Ktor's `json()`: the
 * drf-spectacular `oneOf: [SourceEnum, BlankEnum, NullEnum]` reads `"a"` as `SourceEnum`, `""` as `BlankEnum` and
 * `null` as Kotlin `null` (no `NullEnum` case), rejects an unknown string, and writes each back.
 */
class OnlyNullEnumRuntimeTest {
    private fun holder(fields: String) = Json.decodeFromString<Holder>("{$fields}")

    @Test
    fun theMembersAreTheirCases() {
        val holder = holder(""""source":"a","requiredSource":"","pair":"b"""")
        assertEquals(Optional.Value(Holder.Source.CaseSourceEnum(SourceEnum.A)), holder.source)
        assertEquals(Holder.RequiredSource.CaseBlankEnum(BlankEnum.Empty), holder.requiredSource)
        assertEquals(Optional.Value(SourceEnum.B), holder.pair)
        assertEquals("""{"source":"a","requiredSource":"","pair":"b"}""", Json.encodeToString(holder))
        assertEquals(
            Optional.Value(Holder.Source.CaseBlankEnum(BlankEnum.Empty)),
            holder(""""source":"","requiredSource":"a"""").source,
        )
    }

    @Test
    fun nullIsKotlinNullAndAbsentIsAbsent() {
        val nulls = holder(""""source":null,"requiredSource":null,"pair":null,"direct":null""")
        assertEquals(Holder(Optional.Null, null, Optional.Null, Optional.Null), nulls)
        assertEquals("""{"source":null,"requiredSource":null,"pair":null,"direct":null}""", Json.encodeToString(nulls))
        val absent = holder(""""requiredSource":null""")
        assertEquals(Holder(requiredSource = null), absent)
        assertEquals("""{"requiredSource":null}""", Json.encodeToString(absent))
    }

    @Test
    fun anUnknownStringIsRejectedNotReadAsJson() {
        listOf("source", "requiredSource").forEach { key ->
            val error = assertFailsWith<UnionSerializationException> { holder(""""requiredSource":"a","$key":"c"""") }
            assertEquals(true, "expected one of [a, b, ]" in error.message.orEmpty(), error.message)
        }
        assertFailsWith<SerializationException> { holder(""""requiredSource":"a","pair":"c"""") }
        assertFailsWith<UnionSerializationException> { holder(""""requiredSource":1""") }
    }

    /**
     * A `$ref` to `NullEnum` used as a type is the nullable free-form JSON its other keywords read as (`JsonElement?`):
     * `null` is Kotlin `null`, and it does not check that nothing but `null` is sent.
     */
    @Test
    fun aRefToNullEnumIsNullableJson() {
        assertEquals(Optional.Null, holder(""""requiredSource":"a","direct":null""").direct)
        assertEquals(Optional.Value(JsonPrimitive("x")), holder(""""requiredSource":"a","direct":"x"""").direct)
    }

    @Test
    fun ktorJsonDefaultsSendAndReceiveTheBranches(): Unit = runBlocking {
        var sent = ""
        val api = Api(HttpClient(MockEngine { request ->
            sent = request.body.toByteArray().decodeToString()
            respond("""{"source":null,"requiredSource":"b"}""", headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json() } })
        val received = api.holders.post(Holder(source = Optional.Value(Holder.Source.CaseBlankEnum(BlankEnum.Empty)), requiredSource = null))
        assertEquals("""{"source":"","requiredSource":null}""", sent)
        assertEquals(Holder(source = Optional.Null, requiredSource = Holder.RequiredSource.CaseSourceEnum(SourceEnum.B)), received)
    }
}
