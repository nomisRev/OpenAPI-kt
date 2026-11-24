package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.multipart.nullable.`field`.Api
import io.github.nomisrev.render.test.client.multipart.nullable.`field`.Payment
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/multipart-nullable-field` golden: a multipart field that is `null` sends no part,
 * whether it is required and nullable or optional, and a value sends one. A form-urlencoded body does the same.
 */
class MultipartNullableFieldRuntimeTest {
    private class Recorded(val contentType: String?, val body: ByteArray)

    private val requests = mutableListOf<Recorded>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += Recorded(
                contentType = request.body.contentType?.withoutParameters()?.toString(),
                body = request.body.toByteArray(),
            )
            respond("", HttpStatusCode.NoContent)
        }) {
            install(ContentNegotiation) { json() }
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

    private fun assertMultipart(expected: List<Pair<String, String>>, request: Recorded) {
        assertEquals("multipart/form-data", request.contentType)
        assertEquals(expected, multipartParts(request.body))
    }

    @Test
    fun aNullFieldSendsNoPart(): Unit = runBlocking {
        api.payments.post(account = "a", redirect = null, amount = null, meta = null)
        assertMultipart(listOf("account" to "a"), request())
    }

    @Test
    fun aValueSendsItsPart(): Unit = runBlocking {
        api.payments.post(
            account = "a",
            redirect = "https://example.com/back",
            amount = 12,
            meta = Payment.Meta(tag = "t"),
            note = "n",
        )
        assertMultipart(
            listOf(
                "account" to "a",
                "redirect" to "https://example.com/back",
                "amount" to "12",
                "meta" to """{"tag":"t"}""",
                "note" to "n",
            ),
            request(),
        )
    }

    @Test
    fun aFormBodyLeavesANullFieldOutTheSameWay(): Unit = runBlocking {
        api.formPayments.post(account = "a", redirect = null, amount = null)
        assertEquals("account=a", request().body.decodeToString())

        api.formPayments.post(account = "a", redirect = "r", amount = 12, note = "n")
        assertEquals("account=a&redirect=r&amount=12&note=n", request().body.decodeToString())
    }
}
