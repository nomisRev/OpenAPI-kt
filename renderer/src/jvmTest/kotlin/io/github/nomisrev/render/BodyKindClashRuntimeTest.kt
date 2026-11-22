package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.body.kind.clash.Api
import io.github.nomisrev.render.test.client.body.kind.clash.JsonOrXml
import io.github.nomisrev.render.test.client.body.kind.clash.Pet
import io.github.nomisrev.render.test.client.body.kind.clash.TextJsonOrForm
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.serialization.kotlinx.KotlinxSerializationConverter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Runtime check for the `client/body-kind-clash` golden: request bodies of one Kotlin signature that are sent
 * differently are each sent by the method named after their media type, as that media type; `requestType` only
 * chooses among bodies that are sent the same way, and sets their `Content-Type`.
 */
class BodyKindClashRuntimeTest {
    private class Recorded(val contentType: String?, val body: ByteArray?)

    private val requests = mutableListOf<Recorded>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += Recorded(
                contentType = request.body.contentType?.withoutParameters()?.toString(),
                body = if (request.body is OutgoingContent.NoContent) null else request.body.toByteArray(),
            )
            respond("", HttpStatusCode.NoContent)
        }) {
            install(ContentNegotiation) {
                json()
                // No XML format is on the test classpath: the JSON text under `application/xml` shows which media
                // type `requestType` chose.
                register(ContentType.Application.Xml, KotlinxSerializationConverter(Json))
            }
        })

    private fun request(): Recorded = requests.single().also { requests.clear() }

    /** The `name` and the text of each part of a `multipart/form-data` body. */
    private fun multipartParts(body: ByteArray): List<Pair<String, String>> {
        val text = body.decodeToString()
        val boundary = text.substringBefore("\r\n")
        return text.split(boundary).drop(1).dropLast(1).map { part ->
            val name = part.substringAfter("name=").substringBefore("\r\n").substringBefore(';').trim('"')
            name to part.substringAfter("\r\n\r\n").removeSuffix("\r\n")
        }
    }

    private fun assertSent(contentType: String, body: String, request: Recorded) {
        assertEquals(contentType, request.contentType)
        assertEquals(body, request.body?.decodeToString())
    }

    private fun assertMultipart(expected: List<Pair<String, String>>, request: Recorded) {
        assertEquals("multipart/form-data", request.contentType)
        assertEquals(expected, multipartParts(requireNotNull(request.body)))
    }

    @Test
    fun theFormAndTheMultipartFormOfTheSameFieldsAreSentAsTheirMediaTypes(): Unit = runBlocking {
        api.formOrMultipart.post.xWwwFormUrlencoded("a b", note = "hi")
        assertSent("application/x-www-form-urlencoded", "name=a+b&note=hi", request())

        api.formOrMultipart.post.xWwwFormUrlencoded("a b")
        assertSent("application/x-www-form-urlencoded", "name=a+b", request())

        api.formOrMultipart.post.multipartFormData("a b", note = "hi")
        assertMultipart(listOf("name" to "a b", "note" to "hi"), request())

        api.formOrMultipart.post.multipartFormData("a b")
        assertMultipart(listOf("name" to "a b"), request())
    }

    @Test
    fun theOptionalBodyIsSentAsEitherMediaTypeOrLeftOut(): Unit = runBlocking {
        api.formOrMultipartOptional.post.xWwwFormUrlencoded("a b", note = "hi")
        assertSent("application/x-www-form-urlencoded", "name=a+b&note=hi", request())

        api.formOrMultipartOptional.post.multipartFormData("a b", note = "hi")
        assertMultipart(listOf("name" to "a b", "note" to "hi"), request())

        api.formOrMultipartOptional.post()
        request().let {
            assertNull(it.contentType, "Content-Type")
            assertNull(it.body, "body")
        }
    }

    @Test
    fun theTextAndTheFormOfOneRequiredStringAreSentAsTheirMediaTypes(): Unit = runBlocking {
        api.textOrForm.post.textPlain("a b")
        assertSent("text/plain", "a b", request())

        api.textOrForm.post.xWwwFormUrlencoded("a b")
        assertSent("application/x-www-form-urlencoded", "text=a+b", request())
    }

    @Test
    fun requestTypeChoosesTheMediaTypeOfOneSchema(): Unit = runBlocking {
        api.jsonOrXml.post(Pet("Rex"), JsonOrXml.Post.RequestType.Json)
        assertSent("application/json", """{"name":"Rex"}""", request())

        api.jsonOrXml.post(Pet("Rex"), JsonOrXml.Post.RequestType.Xml)
        assertSent("application/xml", """{"name":"Rex"}""", request())
    }

    @Test
    fun bodiesWithDifferentSignaturesAreBothInvoke(): Unit = runBlocking {
        api.jsonOrForm.post(Pet("Rex"))
        assertSent("application/json", """{"name":"Rex"}""", request())

        api.jsonOrForm.post("a b")
        assertSent("application/x-www-form-urlencoded", "name=a+b", request())
    }

    @Test
    fun twoStringsShareRequestTypeAndTheFormIsItsOwnMethod(): Unit = runBlocking {
        api.textJsonOrForm.post("a b", TextJsonOrForm.Post.RequestType.TextPlain)
        assertSent("text/plain", "a b", request())

        api.textJsonOrForm.post("a b", TextJsonOrForm.Post.RequestType.Json)
        assertSent("application/json", "\"a b\"", request())

        api.textJsonOrForm.post.xWwwFormUrlencoded("a b")
        assertSent("application/x-www-form-urlencoded", "text=a+b", request())
    }
}
