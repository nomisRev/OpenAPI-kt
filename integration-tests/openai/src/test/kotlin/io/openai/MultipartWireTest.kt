package io.openai

import com.sun.net.httpserver.HttpServer
import io.ktor.client.request.forms.formData
import io.ktor.client.plugins.ResponseException
import io.ktor.http.ContentDisposition
import io.ktor.http.ContentType
import io.openai.api.multipart.FilePart
import io.openai.api.OpenAIAPI
import io.openai.model.AudioResponseFormat
import io.openai.model.CreateImageEditRequest.Image
import io.openai.model.CreateTranscriptionRequest
import io.openai.model.TranscriptionInclude
import java.net.InetSocketAddress
import java.util.concurrent.LinkedBlockingQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.runBlocking

class MultipartWireTest {
    private data class Part(
        val name: String,
        val payload: List<Byte>,
        val filename: String? = null,
        val contentType: String? = null,
    )

    private fun capture(call: suspend (OpenAIAPI) -> Unit): List<Part> {
        val requests = LinkedBlockingQueue<Pair<String, ByteArray>>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            try {
                requests.add(exchange.requestHeaders.getFirst("Content-Type") to exchange.requestBody.readBytes())
                exchange.sendResponseHeaders(418, -1)
            } finally {
                exchange.close()
            }
        }
        server.start()
        try {
            OpenAIAPI("http://127.0.0.1:${server.address.port}/v1").use { api ->
                runBlocking { assertFailsWith<ResponseException> { call(api) } }
            }
        } finally {
            server.stop(0)
        }
        val (contentType, bytes) = requests.single()
        val boundary = requireNotNull(ContentType.parse(contentType).parameter("boundary"))
        // ISO-8859-1 maps each byte to one character, including non-UTF-8 file data.
        val sections = bytes.toString(Charsets.ISO_8859_1).split("--$boundary")
        assertEquals("", sections.first())
        assertEquals("--", sections.last().trimEnd('\r', '\n'))
        return sections.drop(1).dropLast(1).map { section ->
            val (headers, body) = section.removePrefix("\r\n").removeSuffix("\r\n").split("\r\n\r\n", limit = 2)
            val disposition = headers.lines().single { it.startsWith("Content-Disposition:", ignoreCase = true) }
            val parameters = ContentDisposition.parse(disposition.substringAfter(':').trim())
            val mediaType = headers.lines().singleOrNull { it.startsWith("Content-Type:", ignoreCase = true) }
            Part(
                requireNotNull(parameters.parameter("name")),
                body.toByteArray(Charsets.ISO_8859_1).toList(),
                parameters.parameter("filename"),
                mediaType?.substringAfter(':')?.trim(),
            )
        }
    }

    private fun text(name: String, value: String) = Part(name, value.encodeToByteArray().toList())

    @Test
    fun imageEditPreservesEachFile() {
        val first = byteArrayOf(-119, 80, 78, 71)
        val second = byteArrayOf(0, -1)
        for ((image, files) in listOf(
            Image.CaseBinary(first) to listOf(first),
            Image.CaseBinaries(listOf(first, second)) to listOf(first, second),
        )) {
            val parts = capture { it.images.edits.post.multipart(image, "edit") }
            assertEquals(files.map { Part("image", it.toList()) } + text("prompt", "edit"), parts)
        }
    }

    @Test
    fun imageEditSendsMetadataPerFile() {
        val foreground = byteArrayOf(-119, 80, 78, 71)
        val background = byteArrayOf(-1, -40, 0)
        val parts = capture {
            it.images.edits.post.multipartFiles(
                image = listOf(
                    FilePart(foreground, "foreground image.png", ContentType.Image.PNG),
                    FilePart(background, "background.jpg", ContentType.Image.JPEG),
                ),
                prompt = "edit",
                mask = FilePart(byteArrayOf(0)),
            )
        }
        assertEquals(listOf(
            Part("image", foreground.toList(), "foreground image.png", "image/png"),
            Part("image", background.toList(), "background.jpg", "image/jpeg"),
            text("prompt", "edit"),
            Part("mask", listOf(0), contentType = "application/octet-stream"),
        ), parts)
    }

    @Test
    fun fileMetadataHonorsDeclaredMediaTypes() {
        val accepted = arrayOf(ContentType.Image.PNG, ContentType.Image.JPEG)
        val defaults = formData { FilePart(byteArrayOf(1)).appendTo(this, "image", *accepted) }
        assertEquals("image/png", defaults.single().headers["Content-Type"])
        val jpeg = FilePart(byteArrayOf(2), contentType = ContentType.Image.JPEG)
        assertEquals("image/jpeg", formData { jpeg.appendTo(this, "image", *accepted) }.single().headers["Content-Type"])
        assertFailsWith<IllegalArgumentException> {
            formData { jpeg.appendTo(this, "image", ContentType.Image.PNG) }
        }
    }

    @Test
    fun transcriptionPreservesScalarValuesAndRepeatedFields() {
        val parts = capture {
            it.audio.transcriptions.post.json(
                file = byteArrayOf(0, -1),
                model = CreateTranscriptionRequest.Model.CaseString("whisper-1"),
                responseFormat = AudioResponseFormat.Json,
                include = listOf(TranscriptionInclude.Logprobs),
                knownSpeakerNames = listOf("Alice", "Bob"),
            )
        }
        assertEquals(listOf(
            Part("file", listOf(0, -1)), text("model", "whisper-1"), text("response_format", "json"),
            text("include", "logprobs"), text("known_speaker_names", "Alice"), text("known_speaker_names", "Bob"),
        ), parts)
    }
}
