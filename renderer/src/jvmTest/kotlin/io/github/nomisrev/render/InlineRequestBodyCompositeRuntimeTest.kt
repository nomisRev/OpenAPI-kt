package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.`inline`.body.composite.Api
import io.github.nomisrev.render.test.client.`inline`.body.composite.Attestations
import io.github.nomisrev.render.test.client.`inline`.body.composite.CheckRuns
import io.github.nomisrev.render.test.client.`inline`.body.composite.Firewalls
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/inline-body-composite` golden, with the default `Json`: the inline body
 * `type: object` + `allOf: [{$ref: Firewall}]` + `required` + `properties` sends the properties of `Firewall` next to
 * its own, and the inline body `type: object` + `oneOf` sends the branch it is called with, with the properties
 * declared next to the `oneOf` (GitHub's `check-runs`).
 */
class InlineRequestBodyCompositeRuntimeTest {
    private val json = Json

    private fun api(sent: MutableList<String>): Api =
        Api(HttpClient(MockEngine { request ->
            (request.body as? OutgoingContent.ByteArrayContent)?.let { sent += it.bytes().decodeToString() }
            respond("", HttpStatusCode.NoContent)
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun theAllOfMembersPropertiesAreSent(): Unit = runBlocking {
        val sent = mutableListOf<String>()
        api(sent).firewalls.post(
            label = "edge",
            tags = listOf("prod"),
            devices = Firewalls.Post.Devices(linodes = listOf(1, 2)),
        )
        assertEquals(
            json.parseToJsonElement("""{ "label": "edge", "tags": ["prod"], "devices": { "linodes": [1, 2] } }"""),
            json.parseToJsonElement(sent.single()),
        )
    }

    @Test
    fun onlyTheRequiredMemberPropertyIsSentWhenTheOthersAreLeftOut(): Unit = runBlocking {
        val sent = mutableListOf<String>()
        api(sent).firewalls.post(label = "edge")
        assertEquals(json.parseToJsonElement("""{ "label": "edge" }"""), json.parseToJsonElement(sent.single()))
    }

    @Test
    fun eachOneOfBranchIsSentAsItsObject(): Unit = runBlocking {
        val sent = mutableListOf<String>()
        val post = api(sent).attestations.deleteRequest.post
        post(Attestations.DeleteRequest.Post.SubjectDigestsStrings(subjectDigests = listOf("sha256:abc")))
        post(Attestations.DeleteRequest.Post.AttestationIdsLongs(attestationIds = listOf(7)))
        assertEquals(
            listOf(
                json.parseToJsonElement("""{ "subject_digests": ["sha256:abc"] }"""),
                json.parseToJsonElement("""{ "attestation_ids": [7] }"""),
            ),
            sent.map(json::parseToJsonElement),
        )
    }

    /** GitHub's `check-runs`: `name` and `head_sha` are declared next to the `oneOf`, and are part of each branch. */
    @Test
    fun eachBranchIsSentWithThePropertiesNextToTheOneOf(): Unit = runBlocking {
        val sent = mutableListOf<String>()
        val post = api(sent).checkRuns.post
        post(
            CheckRuns.Post.Completed(
                name = "build",
                headSha = "abc",
                status = CheckRuns.Post.Completed.Status.Completed,
                conclusion = CheckRuns.Post.Completed.Conclusion.Success,
            )
        )
        post(CheckRuns.Post.QueuedOrInProgress(name = "build", headSha = "abc"))
        assertEquals(
            listOf(
                json.parseToJsonElement(
                    """{ "name": "build", "head_sha": "abc", "status": "completed", "conclusion": "success" }"""
                ),
                json.parseToJsonElement("""{ "name": "build", "head_sha": "abc" }"""),
            ),
            sent.map(json::parseToJsonElement),
        )
    }

    /** With a `discriminator` the body is one sealed type: its cases have the properties next to the `oneOf` too. */
    @Test
    fun aDiscriminatedBodyIsSentWithThePropertiesNextToTheOneOf(): Unit = runBlocking {
        val sent = mutableListOf<String>()
        val put = api(sent).checkRuns.put
        put(CheckRuns.Put.Body.Completed("build", CheckRuns.Put.Body.Completed.Status.Completed, "success"))
        put(CheckRuns.Put.Body.QueuedOrInProgress(name = "build", status = CheckRuns.Put.Body.QueuedOrInProgress.Status.Queued))
        assertEquals(
            listOf(
                json.parseToJsonElement("""{ "name": "build", "status": "completed", "conclusion": "success" }"""),
                json.parseToJsonElement("""{ "name": "build", "status": "queued" }"""),
            ),
            sent.map(json::parseToJsonElement),
        )
    }
}
