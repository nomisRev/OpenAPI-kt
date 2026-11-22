package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.decision.tagged.Cargo
import io.github.nomisrev.render.test.client.union.decision.tagged.Slot
import io.github.nomisrev.render.test.client.union.decision.tagged.Animal
import io.github.nomisrev.render.test.client.union.decision.tagged.Api
import io.github.nomisrev.render.test.client.union.decision.tagged.Event
import io.github.nomisrev.render.test.client.union.decision.tagged.FelineOrCanine
import io.github.nomisrev.render.test.client.union.decision.tagged.Grade
import io.github.nomisrev.render.test.client.union.decision.tagged.Message
import io.github.nomisrev.render.test.client.union.decision.tagged.Node
import io.github.nomisrev.render.test.client.union.decision.tagged.Pet
import io.github.nomisrev.render.test.client.union.decision.tagged.Run
import io.github.nomisrev.render.test.client.union.decision.tagged.UnionSerializationException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/union-decision-tagged` golden, with the default `Json` and Ktor's `json()`: a union
 * with a discriminator whose tags do not each select one case is decided by the tag, then among the cases of that
 * tag, and among the cases without a tag for a value no tag selects. The selected case decodes the object once; a
 * value no case admits fails with a [UnionSerializationException] that says what was expected and tried no case.
 */
class UnionDecisionTaggedRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private inline fun <reified T> decode(json: String): T = Json.decodeFromString(serializer<T>(), json)

    /** [json] decodes as [expected], and [expected] encodes back to [json]. */
    private inline fun <reified T> assertDecodes(json: String, expected: T) {
        val serializer: KSerializer<T> = serializer()
        assertEquals(expected, Json.decodeFromString(serializer, json))
        assertEquals(Json.parseToJsonElement(json), Json.parseToJsonElement(Json.encodeToString(serializer, expected)))
    }

    /** No case admits [json]: the error says so, with the whole value and what was [expected], and tried no case. */
    private inline fun <reified T> assertNoCase(json: String, expected: String) {
        val error = assertFailsWith<UnionSerializationException> { decode<T>(json) }
        val message = error.message.orEmpty()
        assertTrue(message.endsWith(": $expected"), "Expected '$expected' in: $message")
        assertEquals(Json.parseToJsonElement(json), error.payload)
        assertTrue(error.errors.isEmpty(), "Expected no case to be tried, but: ${error.errors}")
    }

    /** [json] is malformed for the case it selects: that case's own error, mentioning [text], not a union error. */
    private inline fun <reified T> assertCaseError(json: String, text: String) {
        val error = assertFailsWith<SerializationException> { decode<T>(json) }
        assertFalse(error is UnionSerializationException, "Expected the case's own error, but was: ${error.message}")
        assertTrue(text in error.message.orEmpty(), "Expected '$text' in: ${error.message}")
    }

    @Test
    fun aTagOfOneCaseSelectsIt(): Unit = runBlocking {
        val remote = Node.Remote(Node.Remote.Type.Remote, "r")
        assertEquals(remote, api("{\"type\":\"remote\",\"remoteId\":\"r\"}").nodes.get())
        assertDecodes<Node>("{\"type\":\"remote\",\"remoteId\":\"r\"}", remote)
        assertDecodes<Node>("{\"type\":\"local\",\"path\":\"p\"}", Node.Local(Node.Local.Type.Local, "p"))
        assertDecodes<Node>("{\"type\":\"leaf\",\"name\":\"n\"}", Node.Leaf(Node.Leaf.Type.Leaf, "n"))
    }

    @Test
    fun aTagOfTwoCasesIsDecidedByTheirKeys(): Unit = runBlocking {
        val local = Node.Local(Node.Local.Type.Node, "p")
        assertEquals(local, api("{\"type\":\"node\",\"path\":\"p\"}").nodes.get())
        assertDecodes<Node>("{\"type\":\"node\",\"path\":\"p\"}", local)
        assertDecodes<Node>("{\"type\":\"node\",\"remoteId\":\"r\"}", Node.Remote(Node.Remote.Type.Node, "r"))
        assertNoCase<Node>("{\"type\":\"node\"}", "expected one of the keys [remoteId, path]")
    }

    /** A tag spelled `null` is the string: the JSON `null` is no tag, though the content of both is `null`. */
    @Test
    fun theJsonNullIsNotTheTagSpelledNull(): Unit = runBlocking {
        val vacant = Slot.Vacant(Slot.Vacant.Type.Null, "s")
        assertEquals(vacant, api("{\"type\":\"null\",\"since\":\"s\"}").slots.get())
        assertDecodes<Slot>("{\"type\":\"null\",\"since\":\"s\"}", vacant)
        assertNoCase<Slot>("{\"type\":null,\"since\":\"s\"}", "expected 'type' to be one of [null, vacant, unset]")
    }

    /** A tag no case has, next to one case without a tag: no case, said by the union, not the error of that case. */
    @Test
    fun anUnknownTagNextToOneCaseWithoutATagIsNoCase(): Unit = runBlocking {
        assertEquals(Cargo.CaseElse(1.5), api("{\"weight\":1.5}").cargos.get())
        assertDecodes<Cargo>("{\"type\":\"crate\",\"label\":\"l\"}", Cargo.Crate(Cargo.Crate.Type.Crate, "l"))
        assertNoCase<Cargo>("{\"type\":\"barrel\",\"weight\":1.5}", "expected 'type' to be one of [crate]")
        assertNoCase<Cargo>("{\"type\":\"barrel\"}", "expected 'type' to be one of [crate]")
        // Without a tag it is the case without one, and what is wrong with it is that case's error.
        assertCaseError<Cargo>("{\"weight\":\"heavy\"}", "heavy")
    }

    @Test
    fun anUnknownTagIsNoCase(): Unit = runBlocking {
        assertNoCase<Node>("{\"type\":\"twig\"}", "expected 'type' to be one of [node, remote, local, leaf]")
        assertNoCase<Node>("{\"name\":\"n\"}", "expected 'type' to be one of [node, remote, local, leaf]")
        assertNoCase<Node>("5", "expected an object")
    }

    @Test
    fun aTagOfTwoCasesIsDecidedByAnotherEnum(): Unit = runBlocking {
        val input = Message.InputMessage(Message.InputMessage.Type.Message, Message.InputMessage.Role.User, "c")
        val output = Message.OutputMessage(Message.OutputMessage.Type.Message, Message.OutputMessage.Role.Assistant, "c")
        assertEquals(input, api("{\"type\":\"message\",\"role\":\"user\",\"content\":\"c\"}").messages.get())
        assertDecodes<Message>("{\"type\":\"message\",\"role\":\"user\",\"content\":\"c\"}", input)
        assertDecodes<Message>("{\"type\":\"message\",\"role\":\"assistant\",\"content\":\"c\"}", output)
        assertDecodes<Message>(
            "{\"type\":\"message\",\"role\":\"assistant\",\"content\":\"c\",\"phase\":\"p\"}",
            output.copy(phase = "p"),
        )
        // The role selects the case; a key the case does not declare is then its own error.
        assertCaseError<Message>("{\"type\":\"message\",\"role\":\"user\",\"content\":\"c\",\"phase\":\"p\"}", "phase")
        assertNoCase<Message>(
            "{\"type\":\"message\",\"role\":\"system\",\"content\":\"c\"}",
            "expected 'role' to be one of [user, assistant]",
        )
    }

    @Test
    fun aValueNoTagSelectsIsDecidedAmongTheCasesWithoutATag(): Unit = runBlocking {
        assertEquals(Pet.Sings(true), api("{\"sings\":true}").pets.get())
        assertDecodes<Pet>("{\"type\":\"cat\",\"name\":\"n\"}", Pet.Cat(Pet.Cat.Type.Cat, "n"))
        assertDecodes<Pet>("{\"barks\":true}", Pet.Barks(true))
        assertDecodes<Pet>("{\"sings\":false}", Pet.Sings(false))
        assertCaseError<Pet>("{\"barks\":\"loud\"}", "loud")
        assertNoCase<Pet>("{\"type\":\"dog\"}", "expected one of the keys [barks, sings]")
        assertNoCase<Pet>("5", "expected an object")
    }

    /** Nothing tells `Sent` from `Received`: the first declared one reads it, and its error is its own. */
    @Test
    fun twoCasesOfOneTagAndOneShapeAreTheFirstDeclared(): Unit = runBlocking {
        assertEquals(Event.Sent(Event.Sent.Type.Message, "t"), api("{\"type\":\"message\",\"text\":\"t\"}").events.get())
        assertCaseError<Event>("{\"type\":\"message\",\"text\":5}", "text")
        assertDecodes<Event>("{\"type\":\"note\",\"text\":\"t\"}", Event.Note(Event.Note.Type.Note, "t"))
        assertNoCase<Event>("{\"type\":\"memo\"}", "expected 'type' to be one of [message, note]")
    }

    @Test
    fun anIntegerTagSelectsItsCase(): Unit = runBlocking {
        assertEquals(Grade.Low(Grade.Low.Level.`2`), api("{\"level\":2}").grades.get())
        assertDecodes<Grade>("{\"level\":1,\"why\":\"w\"}", Grade.Low(Grade.Low.Level.`1`, "w"))
        assertEquals(Grade.Low(Grade.Low.Level.`2`), decode<Grade>("{\"level\":2}"))
        assertNoCase<Grade>("{\"level\":4}", "expected 'level' to be one of [1, 2, 3]")
    }

    /** GitHub's check runs: `status` is the tag, and only a completed run requires it. */
    @Test
    fun anObjectWithoutTheTagIsTheCaseThatDoesNotRequireIt(): Unit = runBlocking {
        assertEquals(Run.Pending(conclusion = "none"), api("{\"conclusion\":\"none\"}").runs.get())
        assertDecodes<Run>("{}", Run.Pending())
        assertDecodes<Run>("{\"status\":\"queued\"}", Run.Pending(status = Run.Pending.Status.Queued))
        assertDecodes<Run>(
            "{\"status\":\"completed\",\"conclusion\":\"ok\"}",
            Run.Completed(Run.Completed.Status.Completed, "ok"),
        )
        // A tag no case has is still no case, and a completed run still requires its conclusion.
        assertNoCase<Run>("{\"status\":\"failed\"}", "expected 'status' to be one of [completed, queued, in_progress]")
        assertCaseError<Run>("{\"status\":\"completed\"}", "conclusion")
    }

    /** A canine without `barks` is a canine: the tag of the base decides, not the keys a subtype may have. */
    @Test
    fun subtypesOfOneBaseAreToldApartByItsTag(): Unit = runBlocking {
        assertEquals(
            FelineOrCanine.CaseCanine(Animal.Canine(name = "rex")),
            api("{\"species\":\"canine\",\"name\":\"rex\"}").felineOrCanines.get(),
        )
        assertDecodes<FelineOrCanine>(
            "{\"species\":\"feline\",\"meows\":true}",
            FelineOrCanine.CaseFeline(Animal.Feline(meows = true)),
        )
        assertNoCase<FelineOrCanine>("{\"species\":\"bird\"}", "expected 'species' to be one of [feline, canine]")
    }
}
