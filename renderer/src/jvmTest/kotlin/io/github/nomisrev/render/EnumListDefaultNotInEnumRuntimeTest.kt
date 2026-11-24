package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.`enum`.list.default.no.member.Api
import io.github.nomisrev.render.test.client.`enum`.list.default.no.member.Filter
import io.github.nomisrev.render.test.client.`enum`.list.default.no.member.Issues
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
 * Runtime check for the `client/enum-list-default-no-member` golden: a list default with an entry that is no member of
 * its enum is not sent when the caller passes nothing, not even its entries that are members.
 */
class EnumListDefaultNotInEnumRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond("", HttpStatusCode.NoContent)
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun aListDefaultWithAnEntryThatIsNoMemberIsNotSent(): Unit = runBlocking {
        api.issues.get()
        // Not `states=open` either: the default of the document is `["open", "all"]`, not `["open"]`.
        assertEquals("", requests.single().url.encodedQuery)
    }

    @Test
    fun theMembersAreSentWhenTheCallerPassesThem(): Unit = runBlocking {
        api.issues.get(states = listOf(Issues.Get.States.Open, Issues.Get.States.Closed))
        assertEquals("states=open&states=closed", requests.single().url.encodedQuery)
    }

    @Test
    fun aPropertyKeepsOnlyAListDefaultOfMembers(): Unit = runBlocking {
        // `states` has no default, so it is passed; `kinds` keeps its default of two members.
        val filter = Filter(states = listOf(Filter.States.Closed))
        assertEquals(listOf(Filter.Kinds.Task, Filter.Kinds.Bug), filter.kinds)
        api.issues.post(filter)
        assertEquals(
            """{"states":["closed"],"kinds":["task","bug"]}""",
            assertIs<TextContent>(requests.single().body).text,
        )
    }
}
