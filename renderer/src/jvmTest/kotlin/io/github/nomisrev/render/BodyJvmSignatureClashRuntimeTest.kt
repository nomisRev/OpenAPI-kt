package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.body.jvm.signature.clash.Api
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Runtime check for the `client/body-jvm-signature-clash` golden: each of two request bodies with the same JVM
 * signature is sent by the method named after its media type, as that media type; bodies whose JVM signatures differ
 * are each sent by `invoke`.
 */
class BodyJvmSignatureClashRuntimeTest {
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
            install(ContentNegotiation) { json() }
        })

    private fun request(): Recorded = requests.single().also { requests.clear() }

    private val bytes = byteArrayOf(1, 2, 3, 0, -1)

    /** The `name` and the bytes of each part of a `multipart/form-data` body. */
    private fun multipartParts(body: ByteArray): List<Pair<String, ByteArray>> {
        // ISO-8859-1 maps every byte to one char, so that the bytes of a part survive the split.
        val text = body.toString(Charsets.ISO_8859_1)
        val boundary = text.substringBefore("\r\n")
        return text.split(boundary).drop(1).dropLast(1).map { part ->
            val name = part.substringAfter("name=").substringBefore("\r\n").substringBefore(';').trim('"')
            name to part.substringAfter("\r\n\r\n").removeSuffix("\r\n").toByteArray(Charsets.ISO_8859_1)
        }
    }

    private fun assertBytes(expected: ByteArray, request: Recorded) {
        assertEquals("application/octet-stream", request.contentType)
        assertContentEquals(expected, request.body)
    }

    private fun assertMultipart(expected: List<Pair<String, ByteArray>>, request: Recorded) {
        assertEquals("multipart/form-data", request.contentType)
        val parts = multipartParts(requireNotNull(request.body))
        assertEquals(expected.map { it.first }, parts.map { it.first })
        expected.zip(parts).forEach { [wanted, sent] -> assertContentEquals(wanted.second, sent.second) }
    }

    @Test
    fun theBytesAreSentAsOctetStream(): Unit = runBlocking {
        api.sharefile.post.octetStream(bytes)
        assertBytes(bytes, request())
    }

    @Test
    fun theFieldIsSentAsAMultipartPart(): Unit = runBlocking {
        api.sharefile.post.multipartFormData(media = bytes)
        assertMultipart(listOf("media" to bytes), request())
    }

    @Test
    fun theMultipartFormWithoutItsOptionalFieldHasNoPart(): Unit = runBlocking {
        api.sharefile.post.multipartFormData()
        assertMultipart(emptyList(), request())
    }

    @Test
    fun theOptionalBodyIsSentAsEitherMediaTypeOrLeftOut(): Unit = runBlocking {
        api.sharefileOptional.post.octetStream(bytes)
        assertBytes(bytes, request())

        api.sharefileOptional.post.multipartFormData(media = bytes)
        assertMultipart(listOf("media" to bytes), request())

        api.sharefileOptional.post()
        request().let {
            assertNull(it.contentType, "Content-Type")
            assertNull(it.body, "body")
        }
    }

    @Test
    fun theTextAndTheFormOfOneStringAreSentAsTheirMediaTypes(): Unit = runBlocking {
        api.note.post.textPlain("a b")
        request().let {
            assertEquals("text/plain", it.contentType)
            assertEquals("a b", it.body?.decodeToString())
        }

        api.note.post.xWwwFormUrlencoded(text = "a b")
        request().let {
            assertEquals("application/x-www-form-urlencoded", it.contentType)
            assertEquals("text=a+b", it.body?.decodeToString())
        }
    }

    @Test
    fun bodiesWithDifferentJvmSignaturesAreBothInvoke(): Unit = runBlocking {
        api.count.post(3)
        request().let {
            assertEquals("application/json", it.contentType)
            assertEquals("3", it.body?.decodeToString())
        }

        api.count.post(count = 3)
        request().let {
            assertEquals("application/x-www-form-urlencoded", it.contentType)
            assertEquals("count=3", it.body?.decodeToString())
        }
    }
}
