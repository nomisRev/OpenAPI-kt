package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.nullable.scalar.component.default.Api
import io.github.nomisrev.render.test.client.nullable.scalar.component.default.F
import io.github.nomisrev.render.test.client.nullable.scalar.component.default.Holder
import io.github.nomisrev.render.test.client.nullable.scalar.component.default.Optional
import io.github.nomisrev.render.test.client.nullable.scalar.component.default.W
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Runtime check for the `client/nullable-scalar-component-default` golden: the `null` of a nullable scalar
 * component is the `null` of its uses. An operation that returns the component, and a property and a parameter that
 * refer to it, take a value and `null`.
 */
class NullableScalarComponentDefaultNullRuntimeTest {
    private val queries = mutableListOf<String>()

    private fun api(body: String = ""): Api =
        Api(HttpClient(MockEngine { request ->
            queries += request.url.encodedQuery
            respond(
                body,
                if (request.url.encodedPath.endsWith("search")) HttpStatusCode.NoContent else HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun anOperationThatReturnsTheComponentReadsAValueAndNull(): Unit = runBlocking {
        assertEquals(W(5), api("5").timeout.get())
        assertNull(api("null").timeout.get())
    }

    @Test
    fun aPropertyThatRefersToTheComponentReadsAValueNullAndAbsent(): Unit = runBlocking {
        assertEquals(
            Holder(w = Optional.Value(W(7)), req = W(5)),
            api("""{"w":7,"req":5}""").holders.get(),
        )
        assertEquals(
            Holder(w = Optional.Null, req = null),
            api("""{"w":null,"req":null}""").holders.get(),
        )
        // The optional property is absent by its own optionality, not by the `default: null` of the component.
        assertEquals(Holder(req = W(5)), api("""{"req":5}""").holders.get())
        assertEquals(Optional.Absent, Holder(req = null).w)
    }

    @Test
    fun aPropertyIsWrittenAsTheBareValueOrNull() {
        assertEquals("""{"w":7,"req":5}""", Json.encodeToString(Holder(w = Optional.Value(W(7)), req = W(5))))
        assertEquals("""{"w":null,"req":null}""", Json.encodeToString(Holder(w = Optional.Null, req = null)))
        assertEquals("""{"req":null}""", Json.encodeToString(Holder(req = null)))
        // A default that is a value is still the default of the wrapped value.
        assertEquals(F(5), F())
    }

    @Test
    fun aParameterThatRefersToTheComponentIsSentOnlyWithAValue(): Unit = runBlocking {
        val api = api()
        api.search.get(req = 5)
        assertEquals("req=5", queries.last())
        api.search.get(req = 5, w = 7)
        assertEquals("w=7&req=5", queries.last())
        api.search.get(req = null)
        assertEquals("", queries.last())
    }
}
