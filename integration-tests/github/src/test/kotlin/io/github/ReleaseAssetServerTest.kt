package io.github

import com.sun.net.httpserver.HttpServer
import io.github.api.GitHubV3RESTAPI
import io.ktor.client.plugins.ResponseException
import java.net.InetSocketAddress
import java.util.concurrent.LinkedBlockingQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.runBlocking

class ReleaseAssetServerTest {
    @Test
    fun listAndUploadUseTheirConfiguredOrigins() = runBlocking {
        val requests = LinkedBlockingQueue<String>()
        fun listener(): HttpServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/") { exchange ->
                try {
                    exchange.requestBody.readBytes()
                    requests.add("${exchange.requestMethod} http://${exchange.requestHeaders.getFirst("Host")}${exchange.requestURI}")
                    exchange.sendResponseHeaders(418, -1)
                } finally {
                    exchange.close()
                }
            }
            start()
        }

        val api = listener()
        val uploads = listener()
        try {
            val root = "http://127.0.0.1:${api.address.port}/api/v3"
            val uploadRoot = "http://127.0.0.1:${uploads.address.port}/uploads"
            GitHubV3RESTAPI(root, uploadsUrl = uploadRoot).use { client ->
                val assets = client.repos.owner("octo").repo("test").releases.releaseId(42).assets
                assertFailsWith<ResponseException> { assets.get() }
                assertFailsWith<ResponseException> { assets.post("test.bin", body = byteArrayOf(1)) }
            }
            val path = "repos/octo/test/releases/42/assets"
            assertEquals(listOf("GET $root/$path", "POST $uploadRoot/$path?name=test.bin"), requests.toList())
        } finally {
            uploads.stop(0)
            api.stop(0)
        }
    }
}
