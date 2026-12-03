package io.openai

import com.sun.net.httpserver.HttpServer
import io.openai.api.OpenAIAPI
import io.openai.model.CreateSkillBodyJson
import java.net.InetSocketAddress
import java.util.concurrent.LinkedBlockingQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

class BinaryJsonWireTest {
    @Test
    fun skillFilesAreJsonStringsOnTheWire() = runBlocking {
        val requests = LinkedBlockingQueue<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/skills") { exchange ->
            try {
                requests.add(exchange.requestBody.readBytes().decodeToString())
                val response = """{"id":"s","object":"skill","name":"s","description":"","created_at":1,"default_version":"1","latest_version":"1"}""".encodeToByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, response.size.toLong())
                exchange.responseBody.write(response)
            } finally {
                exchange.close()
            }
        }
        server.start()
        try {
            OpenAIAPI("http://127.0.0.1:${server.address.port}").use { api ->
                for ((files, expected) in listOf(
                    CreateSkillBodyJson.Files.CaseString("NE") to """{"files":"NE"}""",
                    CreateSkillBodyJson.Files.CaseStrings(listOf("NE", "SW")) to """{"files":["NE","SW"]}""",
                    CreateSkillBodyJson.Files.CaseStrings(emptyList()) to """{"files":[]}""",
                )) {
                    assertEquals("s", api.skills.post.json(CreateSkillBodyJson(files)).id)
                    assertEquals(Json.parseToJsonElement(expected), Json.parseToJsonElement(requests.remove()))
                }
            }
        } finally {
            server.stop(0)
        }
    }
}
