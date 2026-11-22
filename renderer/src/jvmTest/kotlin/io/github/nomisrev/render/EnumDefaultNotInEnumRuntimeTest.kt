package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.`enum`.default.no.member.Api
import io.github.nomisrev.render.test.client.`enum`.default.no.member.Documents
import io.github.nomisrev.render.test.client.`enum`.default.no.member.Record
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Runtime check for the `client/enum-default-no-member` golden: a `default` that is no member of its `enum` is not
 * sent when the caller passes nothing, and no other member is sent in its place.
 */
class EnumDefaultNotInEnumRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond("", HttpStatusCode.NoContent)
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun aDefaultThatIsNoMemberIsNotSent(): Unit = runBlocking {
        api.documents.delete()
        // Only `kept`, whose default is a member, is sent: not `test=%20no` for the default `no`.
        assertEquals("kept=b", requests.single().url.encodedQuery)
    }

    @Test
    fun theMemberWithALeadingSpaceIsSentWhenTheCallerPassesIt(): Unit = runBlocking {
        api.documents.delete(test = Documents.Delete.Test.No, kept = null)
        assertEquals("test=%20no", requests.single().url.encodedQuery)
    }

    @Test
    fun aPropertyKeepsOnlyADefaultThatIsAMember(): Unit = runBlocking {
        // `status` has no default (its `none` is no member), so it is passed; `kind` keeps its member default `a`.
        val record = Record(status = Record.Status.Delivered)
        assertEquals(Record.Kind.A, record.kind)
        api.documents.post(record)
        assertEquals("""{"status":"delivered","kind":"a"}""", assertIs<TextContent>(requests.single().body).text)
    }
}
