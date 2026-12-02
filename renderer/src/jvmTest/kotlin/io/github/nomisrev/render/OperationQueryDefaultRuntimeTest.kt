package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.operations.defaults.Api
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class OperationQueryDefaultRuntimeTest {
    @Test
    fun omittedAndExplicitOptionalDefaultsProduceDifferentQueries() = runBlocking {
        val queries = mutableListOf<String>()
        Api(HttpClient(MockEngine { request ->
            queries += request.url.encodedQuery
            respond("", HttpStatusCode.OK)
        })).use { api ->
            api.items.get()
            api.items.get(offset = 0)
            api.items.get(limit = 5, offset = null)
        }
        assertEquals(listOf("limit=20", "limit=20&offset=0", "limit=5"), queries)
    }
}
