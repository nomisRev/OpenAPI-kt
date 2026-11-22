package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.operation.tagged.case.helper.api.Api
import io.github.nomisrev.render.test.client.operation.tagged.case.helper.api.Direct
import io.github.nomisrev.render.test.client.operation.tagged.case.helper.api.P
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/operation-tagged-case-helper` goldens: each case of a union with a discriminator that
 * an operation declares is read by its tag and written with it, also the case that has no property for the tag. The
 * serializer of that case extended a class that no generated file declared, and the generated code did not compile.
 */
class OperationTaggedCaseHelperRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun theCaseWithoutThePropertyIsReadByItsTagAndWrittenWithIt(): Unit = runBlocking {
        val b = P.Get.Response.Data.B(b = 1)
        assertEquals(P.Get.Response(data = b), api("""{"data":{"type":"B","b":1}}""").p.get())
        assertEquals("""{"type":"B","b":1}""", Json.encodeToString(P.Get.Response.Data.serializer(), b))
        assertEquals("""{"data":{"type":"B","b":1}}""", Json.encodeToString(P.Get.Response.serializer(), P.Get.Response(b)))
        // Written with its tag as the case itself too, not only as a case of the union.
        assertEquals("""{"type":"B","b":1}""", Json.encodeToString(P.Get.Response.Data.B.serializer(), b))
    }

    @Test
    fun theCaseWithThePropertyIsReadByItsValuesAndWrittenWithIt(): Unit = runBlocking {
        val a = P.Get.Response.Data.A(type = P.Get.Response.Data.A.Type.X, a = "s")
        assertEquals(P.Get.Response(data = a), api("""{"data":{"type":"x","a":"s"}}""").p.get())
        assertEquals("""{"type":"x","a":"s"}""", Json.encodeToString(P.Get.Response.Data.serializer(), a))
    }

    @Test
    fun theCasesOfAUnionThatIsTheResponseAreReadAndWritten(): Unit = runBlocking {
        val b = Direct.Get.Response.B(b = 2)
        assertEquals<Any?>(b, api("""{"type":"B","b":2}""").direct.get())
        assertEquals("""{"type":"B","b":2}""", Json.encodeToString(Direct.Get.Response.serializer(), b))

        val a = Direct.Get.Response.A(type = Direct.Get.Response.A.Type.Y, a = "s")
        assertEquals<Any?>(a, api("""{"type":"y","a":"s"}""").direct.get())
        assertEquals("""{"type":"y","a":"s"}""", Json.encodeToString(Direct.Get.Response.serializer(), a))
    }
}
