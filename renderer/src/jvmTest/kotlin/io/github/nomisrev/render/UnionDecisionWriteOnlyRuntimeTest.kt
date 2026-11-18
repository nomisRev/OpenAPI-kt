package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.decision.write.only.Api
import io.github.nomisrev.render.test.client.union.decision.write.only.CredentialRead
import io.github.nomisrev.render.test.client.union.decision.write.only.CredentialWrite
import io.github.nomisrev.render.test.client.union.decision.write.only.PasswordRead
import io.github.nomisrev.render.test.client.union.decision.write.only.PasswordWrite
import io.github.nomisrev.render.test.client.union.decision.write.only.Token
import io.github.nomisrev.render.test.client.union.decision.write.only.UnionSerializationException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.content.TextContent
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/union-decision-write-only` golden: `Password` requires the `writeOnly` key `secret`,
 * so a response (`CredentialRead`) never has it and is selected by `login`, while a request (`CredentialWrite`) has it.
 */
class UnionDecisionWriteOnlyRuntimeTest {
    @Test
    fun aResponseWithoutTheWriteOnlyKeyIsStillThatCase(): Unit = runBlocking {
        val api = Api(HttpClient(MockEngine {
            respond("""{"login":"l"}""", headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json() } })
        assertEquals(CredentialRead.CasePasswordRead(PasswordRead(login = "l")), api.credentials.get())
        assertEquals(CredentialRead.CaseToken(Token("t")), Json.decodeFromString<CredentialRead>("""{"token":"t"}"""))
        val error = assertFailsWith<UnionSerializationException> { Json.decodeFromString<CredentialRead>("""{"secret":"s"}""") }
        assertTrue("expected one of the keys [login, token]" in error.message.orEmpty(), error.message)
    }

    @Test
    fun aRequestHasTheWriteOnlyKeyAndRoundTrips(): Unit = runBlocking {
        var sent: String? = null
        val api = Api(HttpClient(MockEngine { request ->
            sent = (request.body as TextContent).text
            respond("", HttpStatusCode.NoContent)
        }) { install(ContentNegotiation) { json() } })
        val password = CredentialWrite.CasePasswordWrite(PasswordWrite(secret = "s", login = "l"))
        api.credentials.post(password)
        assertEquals("""{"secret":"s","login":"l"}""", sent)
        assertEquals(password, Json.decodeFromString<CredentialWrite>(sent!!))
        val token = CredentialWrite.CaseToken(Token("t"))
        assertEquals(token, Json.decodeFromString<CredentialWrite>(Json.encodeToString<CredentialWrite>(token)))
        val error = assertFailsWith<UnionSerializationException> { Json.decodeFromString<CredentialWrite>("""{"login":"l"}""") }
        assertTrue("expected one of the keys [secret, token]" in error.message.orEmpty(), error.message)
    }
}
