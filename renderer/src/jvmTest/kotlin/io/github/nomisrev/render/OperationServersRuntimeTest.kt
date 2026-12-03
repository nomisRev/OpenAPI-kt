package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.operation.servers.Api
import io.ktor.client.HttpClientConfig
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class OperationServersRuntimeTest {
    @Test
    fun sendsEachOperationToItsOwnServer() = runBlocking {
        val root = "http://root.example.com:9000/v2"
        val configure: HttpClientConfig<*>.() -> Unit = {}
        Api(root, configure).use { api ->
            api.ordinary.get()
            assertEquals("$root/ordinary", RecordingEngineContainer.requests.last())
            api.files.id("a/b c").get()
            assertEquals("https://files.example.com/v1/files/a%2Fb%20c", RecordingEngineContainer.requests.last())
            api.files.id("a/b c").post()
            assertEquals("https://uploads.example.com:8443/media/files/a%2Fb%20c?token=abc", RecordingEngineContainer.requests.last())
        }
    }

    @Test
    fun aRelativeServerNeedsTheDeploymentUrlToResolveIt() = runBlocking {
        val root = "https://root.example.com"
        Api(root).use { api ->
            assertFailsWith<IllegalStateException> { api.relative.get() }
        }
        Api(root, serverUrl = "https://specs.example.com/deployment").use { api ->
            api.relative.get()
            assertEquals("https://specs.example.com/deployment/relative", RecordingEngineContainer.requests.last())
        }
    }

    @Test
    fun twoClientsCanOverrideServersIndependently() = runBlocking {
        val root = "https://git.example.com/api/v3"
        Api(root, uploadsUrl = "https://git.example.com/uploads").use { enterprise ->
            Api(root, filesUrl = "https://proxy.example.com/files/") {}.use { proxy ->
                enterprise.files.id("1").post()
                assertEquals("https://git.example.com/uploads/files/1", RecordingEngineContainer.requests.last())
                proxy.files.id("1").post()
                assertEquals("https://uploads.example.com:8443/media/files/1?token=abc", RecordingEngineContainer.requests.last())
                proxy.files.id("1").get()
                assertEquals("https://proxy.example.com/files/files/1", RecordingEngineContainer.requests.last())
                enterprise.ordinary.get()
                assertEquals("$root/ordinary", RecordingEngineContainer.requests.last())
            }
        }
    }
}
