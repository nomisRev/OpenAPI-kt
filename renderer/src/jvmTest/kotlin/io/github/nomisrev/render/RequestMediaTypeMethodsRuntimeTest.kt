package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.request.media.type.methods.Api
import io.github.nomisrev.render.test.client.request.media.type.methods.InfluxQlQuery
import io.github.nomisrev.render.test.client.request.media.type.methods.Pet
import io.github.nomisrev.render.test.client.request.media.type.methods.Query
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.KotlinxSerializationConverter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Runtime check for the `client/request-media-type-methods` golden: every method named after a request media type
 * sends its body as that media type, and the `invoke` of an optional body sends none.
 */
class RequestMediaTypeMethodsRuntimeTest {
    /** [accepted] is every media type of the `Accept` header, in the order they were sent. */
    private class Recorded(val contentType: ContentType?, val accepted: List<String>, val body: ByteArray?)

    private val requests = mutableListOf<Recorded>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += Recorded(
                contentType = request.body.contentType,
                accepted = request.headers.getAll(HttpHeaders.Accept).orEmpty().flatMap { it.split(",") }.map { it.trim() },
                body = if (request.body is OutgoingContent.NoContent) null else request.body.toByteArray(),
            )
            if (request.url.encodedPath.endsWith("negotiated")) {
                // Answered as the media type of the request body, or as JSON for a form: both are read as one type.
                val sent = request.body.contentType?.withoutParameters()
                val answer = if (sent == ContentType.Application.Xml) "application/xml" else "application/json"
                respond("""{"name":"Rex"}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, answer))
            } else if (request.url.encodedPath.endsWith("ranged-response")) {
                respond(byteArrayOf(7, 8), HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "image/png"))
            } else {
                respond("", HttpStatusCode.NoContent)
            }
        }) {
            install(ContentNegotiation) {
                json()
                // No XML format is on the test classpath: the JSON text under `application/xml` shows the media type
                // the method sent.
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

    /** Ktor adds the charset it encodes a `String` body of a `text` media type in. */
    private val textPlainUtf8 = "text/plain; charset=UTF-8"

    /** [contentType] is the whole `Content-Type`, parameters included. */
    private fun assertSent(contentType: String, body: String, request: Recorded) {
        assertEquals(contentType, request.contentType?.toString())
        assertEquals(body, request.body?.decodeToString())
    }

    private fun assertMultipart(expected: List<Pair<String, String>>, request: Recorded) {
        assertEquals("multipart/form-data", request.contentType?.withoutParameters()?.toString())
        assertEquals(expected, multipartParts(requireNotNull(request.body)))
    }

    @Test
    fun oneSchemaIsSentAsJsonOrAsXml(): Unit = runBlocking {
        api.jsonOrXml.post.json(Pet("Rex"))
        assertSent("application/json", """{"name":"Rex"}""", request())

        api.jsonOrXml.post.xml(Pet("Rex"))
        assertSent("application/xml", """{"name":"Rex"}""", request())
    }

    @Test
    fun theObjectIsSentAsJsonAndTheFormAsPairs(): Unit = runBlocking {
        api.jsonOrForm.post.json(Pet("Rex"))
        assertSent("application/json", """{"name":"Rex"}""", request())

        api.jsonOrForm.post.form("a b")
        assertSent("application/x-www-form-urlencoded", "name=a+b", request())
    }

    @Test
    fun theFormAndTheMultipartFormOfTheSameFieldsAreSentAsTheirMediaTypes(): Unit = runBlocking {
        api.formOrMultipart.post.form("a b", note = "hi")
        assertSent("application/x-www-form-urlencoded", "name=a+b&note=hi", request())

        api.formOrMultipart.post.form("a b")
        assertSent("application/x-www-form-urlencoded", "name=a+b", request())

        api.formOrMultipart.post.multipart("a b", note = "hi")
        assertMultipart(listOf("name" to "a b", "note" to "hi"), request())

        api.formOrMultipart.post.multipart("a b")
        assertMultipart(listOf("name" to "a b"), request())
    }

    @Test
    fun theTextAndTheFormOfOneRequiredStringAreSentAsTheirMediaTypes(): Unit = runBlocking {
        api.textOrForm.post.textPlain("a b")
        assertSent(textPlainUtf8, "a b", request())

        api.textOrForm.post.form("a b")
        assertSent("application/x-www-form-urlencoded", "text=a+b", request())
    }

    @Test
    fun theBytesAndTheMultipartFormOfOneBinaryFieldAreSentAsTheirMediaTypes(): Unit = runBlocking {
        val bytes = byteArrayOf(1, 2, 3)
        api.bytesOrMultipart.post.octetStream(bytes)
        request().let {
            assertEquals("application/octet-stream", it.contentType?.toString())
            assertContentEquals(bytes, it.body)
        }

        api.bytesOrMultipart.post.multipart("abc".encodeToByteArray())
        assertMultipart(listOf("media" to "abc"), request())

        api.bytesOrMultipart.post.multipart()
        assertMultipart(emptyList(), request())
    }

    @Test
    fun theVendorMediaTypeIsSentAsItIs(): Unit = runBlocking {
        api.jsonOrFlux.post.json(Pet("Rex"))
        assertSent("application/json", """{"name":"Rex"}""", request())

        api.jsonOrFlux.post.vndFlux("from(bucket: \"b\")")
        assertSent("application/vnd.flux", "from(bucket: \"b\")", request())
    }

    @Test
    fun eachCaseOfTheOneOfIsSentAsJsonAndTheStringAsText(): Unit = runBlocking {
        api.oneOfOrText.post.json(Query("q"))
        assertSent("application/json", """{"query":"q"}""", request())

        api.oneOfOrText.post.json(InfluxQlQuery("i"))
        assertSent("application/json", """{"influxQl":"i"}""", request())

        api.oneOfOrText.post.textPlain("q")
        assertSent(textPlainUtf8, "q", request())
    }

    @Test
    fun theOptionalBodyIsSentAsEitherMediaTypeOrLeftOut(): Unit = runBlocking {
        api.optional.post.json(Pet("Rex"))
        assertSent("application/json", """{"name":"Rex"}""", request())

        api.optional.post.form("a b")
        assertSent("application/x-www-form-urlencoded", "name=a+b", request())

        api.optional.post()
        request().let {
            assertNull(it.contentType, "Content-Type")
            assertNull(it.body, "body")
        }

        api.optional.post.json()
        request().let {
            assertNull(it.contentType, "Content-Type")
            assertNull(it.body, "body")
        }
    }

    private fun assertNoBody(request: Recorded) {
        assertNull(request.contentType, "Content-Type")
        assertNull(request.body, "body")
    }

    @Test
    fun anOptionalBodyOfSeveralMediaTypesIsLeftOutByInvoke(): Unit = runBlocking {
        api.optionalJsonOrXml.post()
        assertNoBody(request())
        api.optionalJsonOrXml.post.json()
        assertNoBody(request())
        api.optionalJsonOrXml.post.xml(Pet("Rex"))
        assertSent("application/xml", """{"name":"Rex"}""", request())

        api.optionalSchemaless.post()
        assertNoBody(request())
        api.optionalSchemaless.post.json("a")
        assertSent("application/json", "\"a\"", request())
        api.optionalSchemaless.post.pdf { setBody(byteArrayOf(1, 2)) }
        request().let {
            assertEquals("application/pdf", it.contentType?.toString())
            assertContentEquals(byteArrayOf(1, 2), it.body)
        }

        api.optionalOneOf.post()
        assertNoBody(request())
        api.optionalOneOf.post.json(Query("q"))
        assertSent("application/json", """{"query":"q"}""", request())
        api.optionalOneOf.post.textPlain("q")
        assertSent(textPlainUtf8, "q", request())
    }

    @Test
    fun everyResponseMediaTypeIsAcceptedAndTheRequestMediaTypeIsSent(): Unit = runBlocking {
        val both = listOf("application/json", "application/xml")
        assertEquals(Pet("Rex"), api.negotiated.post.xml(Pet("Tom")))
        request().let {
            assertEquals(both, it.accepted)
            assertSent("application/xml", """{"name":"Tom"}""", it)
        }
        assertEquals(Pet("Rex"), api.negotiated.post.form("a b"))
        request().let {
            assertEquals(both, it.accepted)
            assertSent("application/x-www-form-urlencoded", "name=a+b", it)
        }
        assertEquals(Pet("Rex"), api.negotiated.post.multipart("a b"))
        request().let {
            assertEquals(both, it.accepted)
            assertMultipart(listOf("name" to "a b"), it)
        }
    }

    @Test
    fun theFormWithACharsetSendsItsOwnContentType(): Unit = runBlocking {
        api.formCharsets.post.form("a b")
        assertSent("application/x-www-form-urlencoded", "name=a+b", request())

        api.formCharsets.post.form2("a b")
        assertSent("application/x-www-form-urlencoded; charset=utf-8", "name=a+b", request())
    }

    @Test
    fun eachRangeIsSentAsTheMediaTypeInItTheCallerGives(): Unit = runBlocking {
        val bytes = byteArrayOf(1, 2, 3)
        api.imageOrVideo.post.image(bytes, ContentType.Image.PNG)
        request().let {
            assertEquals("image/png", it.contentType?.toString())
            assertContentEquals(bytes, it.body)
        }

        api.imageOrVideo.post.video(bytes, ContentType.Video.MP4)
        request().let {
            assertEquals("video/mp4", it.contentType?.toString())
            assertContentEquals(bytes, it.body)
        }
    }

    @Test
    fun theBytesOfAnyMediaTypeAreSentAsOctetStreamNextToJson(): Unit = runBlocking {
        val bytes = byteArrayOf(1, 2, 3)
        api.anyOrJson.post.any(bytes)
        request().let {
            assertEquals("application/octet-stream", it.contentType?.toString())
            assertContentEquals(bytes, it.body)
        }

        api.anyOrJson.post.json(Pet("Rex"))
        assertSent("application/json", """{"name":"Rex"}""", request())
    }

    @Test
    fun theStringOfAnyApplicationSubtypeIsSentAsAJsonStringNextToText(): Unit = runBlocking {
        api.applicationOrText.post.application("a b")
        assertSent("application/json", "\"a b\"", request())

        api.applicationOrText.post.textPlain("a b")
        assertSent(textPlainUtf8, "a b", request())
    }

    @Test
    fun theMultipartFormKeepsItsNameNextToTheRangeOfEveryMultipartSubtype(): Unit = runBlocking {
        api.multipartRange.post.multipart("a b")
        assertMultipart(listOf("name" to "a b"), request())

        api.multipartRange.post.multipart2(null)
        assertMultipart(emptyList(), request())

        val bytes = byteArrayOf(0, -1, 13, 10, 42)
        api.multipartRange.post.multipart2(bytes)
        request().let {
            val contentType = requireNotNull(it.contentType)
            assertEquals(ContentType.MultiPart.FormData, contentType.withoutParameters())
            val boundary = requireNotNull(contentType.parameter("boundary"))
            val wire = requireNotNull(it.body).toString(Charsets.ISO_8859_1)
            val headers = wire.substringBefore("\r\n\r\n").lines()
            assertEquals("--$boundary", headers.first())
            assertEquals("file", headers.single { header -> header.startsWith("Content-Disposition:", ignoreCase = true) }
                .substringAfter("name=").trim('"'))
            assertContentEquals(
                bytes + "\r\n--$boundary--\r\n".encodeToByteArray(),
                wire.substringAfter("\r\n\r\n").toByteArray(Charsets.ISO_8859_1),
            )
        }
    }

    @Test
    fun everyResponseRangeIsAcceptedAndTheRequestMediaTypeIsSent(): Unit = runBlocking {
        assertContentEquals(byteArrayOf(7, 8), api.rangedResponse.post.json(Pet("Tom")))
        request().let {
            // Then the media types of the converters of the client, which content negotiation adds.
            assertEquals(listOf("image/*", "*/*"), it.accepted.take(2))
            assertSent("application/json", """{"name":"Tom"}""", it)
        }
        assertContentEquals(byteArrayOf(7, 8), api.rangedResponse.post.form("a b"))
        request().let {
            // Then the media types of the converters of the client, which content negotiation adds.
            assertEquals(listOf("image/*", "*/*"), it.accepted.take(2))
            assertSent("application/x-www-form-urlencoded", "name=a+b", it)
        }
    }

    @Test
    fun oneMediaTypeIsInvoke(): Unit = runBlocking {
        api.single.post(Pet("Rex"))
        assertSent("application/json", """{"name":"Rex"}""", request())
    }
}
