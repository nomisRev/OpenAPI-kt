package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.response.media.type.methods.Api
import io.github.nomisrev.render.test.client.response.media.type.methods.GroupedInline
import io.github.nomisrev.render.test.client.response.media.type.methods.GroupedStatuses
import io.github.nomisrev.render.test.client.response.media.type.methods.Pet
import io.github.nomisrev.render.test.client.response.media.type.methods.SameInline
import io.github.nomisrev.render.test.client.response.media.type.methods.SameStatuses
import io.github.nomisrev.render.test.client.response.media.type.methods.TwoGroups
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.KotlinxSerializationConverter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Runtime check for the `client/response-media-type-methods` golden (`ResponseMediaTypeMethodsSpec`): the `Accept`
 * and `Content-Type` each method sends, and that a response of each media type a method accepts is read.
 *
 * No XML, YAML or CBOR format is on the test classpath: the client reads those media types with its JSON converter,
 * so a JSON text labelled `application/xml` shows that the response is read by its `Content-Type`.
 */
class ResponseMediaTypeMethodsRuntimeTest {
    /** [accepted] is every media type of the `Accept` header, in the order they were sent. */
    private class Sent(val accepted: List<String>, val contentType: String?, val body: String?)

    private val xml = "application/xml"
    private val json = "application/json"
    private val pdf = "application/pdf"
    private val rex = """{"name":"Rex"}"""
    private val tom = Pet("Tom")
    private val tomSent = """{"name":"Tom"}"""

    /** An api whose every request is answered with [body] as [contentType], and what it was sent. */
    private fun api(
        contentType: String,
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
        sent: MutableList<Sent> = mutableListOf(),
        negotiating: Boolean = true,
    ): Api =
        Api(HttpClient(MockEngine { request ->
            sent += Sent(
                accepted = request.headers.getAll(HttpHeaders.Accept).orEmpty().flatMap { it.split(",") }.map { it.trim() },
                contentType = request.body.contentType?.toString(),
                body = if (request.body is OutgoingContent.NoContent) null else request.body.toByteArray().decodeToString(),
            )
            respond(body, status, headersOf(HttpHeaders.ContentType, contentType))
        }) {
            if (negotiating) {
                install(ContentNegotiation) {
                    json()
                    for (subtype in listOf("xml", "yaml", "cbor")) {
                        register(ContentType("application", subtype), KotlinxSerializationConverter(Json))
                    }
                }
            }
        })

    /**
     * What [call] sends through a client without content negotiation, which adds the media types of its converters
     * to `Accept`: the header is then what the method itself sends. Bytes and text are read without a converter;
     * a model is not, so the result of [call] is not looked at.
     */
    private fun sent(call: suspend Api.() -> Unit): Sent = runBlocking {
        val sent = mutableListOf<Sent>()
        runCatching { api(pdf, "%PDF", sent = sent, negotiating = false).call() }
        sent.single()
    }

    /** What [call] sends with the JSON body `tom` through the negotiating client. */
    private fun sentWithBody(call: suspend Api.() -> Unit): Sent = runBlocking {
        val sent = mutableListOf<Sent>()
        runCatching { api(json, rex, sent = sent).call() }
        sent.single()
    }

    private fun assertSent(accepted: List<String>, contentType: String?, body: String?, sent: Sent) {
        assertEquals(accepted, sent.accepted.take(accepted.size), "Accept")
        assertEquals(contentType, sent.contentType, "Content-Type")
        assertEquals(body, sent.body, "body")
    }

    // 1. Every response media type gives the same type.

    @Test
    fun oneMethodAcceptsEveryMediaTypeAndReadsEach(): Unit = runBlocking {
        assertEquals(listOf(json, xml), sent { same.get() }.accepted)
        for (contentType in listOf(json, xml)) {
            assertEquals(Pet("Rex"), api(contentType, rex).same.get())
            assertEquals(SameInline.Get.Response(a = "x"), api(contentType, """{"a":"x"}""").sameInline.get())
        }
        assertEquals(listOf(json, xml), sent { sameInline.get() }.accepted)
    }

    @Test
    fun theSealedResponseOfSeveralStatusesIsReadFromEitherMediaType(): Unit = runBlocking {
        assertEquals(listOf(json, xml), sent { sameStatuses.get() }.accepted)
        for (contentType in listOf(json, xml)) {
            assertEquals(SameStatuses.Get.Response.Ok(Pet("Rex")), api(contentType, rex).sameStatuses.get())
            assertEquals(
                SameStatuses.Get.Response.Created(SameStatuses.Get.Response.CreatedBody(a = "x")),
                api(contentType, """{"a":"x"}""", HttpStatusCode.Created).sameStatuses.get(),
            )
        }
        assertEquals(
            SameStatuses.Get.Response.NotFound("gone"),
            api(json, "\"gone\"", HttpStatusCode.NotFound).sameStatuses.get(),
        )
    }

    @Test
    fun theMethodsOfTheRequestMediaTypesEachAcceptEveryResponseMediaType(): Unit = runBlocking {
        assertSent(listOf(json, xml), json, tomSent, sentWithBody { sameWithBody.post.json(tom) })
        assertSent(listOf(json, xml), xml, tomSent, sentWithBody { sameWithBody.post.xml(tom) })
        assertEquals(Pet("Rex"), api(xml, rex).sameWithBody.post.json(tom))
        assertEquals(Pet("Rex"), api(json, rex).sameWithBody.post.xml(tom))
    }

    @Test
    fun aStringIsAJsonStringOrTheTextByItsContentType(): Unit = runBlocking {
        assertEquals(listOf(json, "text/plain"), sent { strings.get() }.accepted)
        assertEquals("a\"b", api(json, """"a\"b"""").strings.get())
        assertEquals(""""a\"b"""", api("text/plain", """"a\"b"""").strings.get())
    }

    // 2. The types differ, and the request has no choice.

    @Test
    fun aMethodPerResponseMediaTypeAcceptsItsOwn(): Unit = runBlocking {
        assertEquals(listOf(json), sent { different.get.json() }.accepted)
        assertEquals(listOf(pdf), sent { different.get.pdf() }.accepted)
        assertEquals(Pet("Rex"), api(json, rex).different.get.json())
        assertContentEquals("%PDF".encodeToByteArray(), api(pdf, "%PDF").different.get.pdf())

        assertSent(listOf(json), json, tomSent, sentWithBody { differentOneRequest.post.json(tom) })
        assertSent(listOf(pdf), json, tomSent, sentWithBody { differentOneRequest.post.pdf(tom) })
        assertContentEquals("%PDF".encodeToByteArray(), api(pdf, "%PDF").differentOneRequest.post.pdf(tom))
    }

    // 3. The types differ, and the request has several media types.

    @Test
    fun theMethodOfARequestMediaTypeAcceptsItsOwnResponseMediaTypeOrTheFirst(): Unit = runBlocking {
        assertSent(listOf(json), json, tomSent, sentWithBody { crossed.post.json(tom) })
        // XML is no response media type: the first one declared, JSON.
        assertSent(listOf(json), xml, tomSent, sentWithBody { crossed.post.xml(tom) })
        assertSent(listOf(pdf), json, tomSent, sentWithBody { crossed.post.jsonAcceptingPdf(tom) })
        assertSent(listOf(pdf), xml, tomSent, sentWithBody { crossed.post.xmlAcceptingPdf(tom) })

        assertEquals(Pet("Rex"), api(json, rex).crossed.post.xml(tom))
        assertContentEquals("%PDF".encodeToByteArray(), api(pdf, "%PDF").crossed.post.xmlAcceptingPdf(tom))
    }

    @Test
    fun theFirstResponseMediaTypeIsTheOneOfTheDocument(): Unit = runBlocking {
        assertSent(listOf(pdf), xml, tomSent, sentWithBody { crossedFirst.post.xml(tom) })
        assertSent(listOf(pdf), "application/x-www-form-urlencoded", "name=a+b", sentWithBody { crossedFirst.post.form("a b") })
        assertSent(listOf(json), xml, tomSent, sentWithBody { crossedFirst.post.xmlAcceptingJson(tom) })
        assertSent(listOf(json), "application/x-www-form-urlencoded", "name=a+b", sentWithBody { crossedFirst.post.formAcceptingJson("a b") })

        assertContentEquals("%PDF".encodeToByteArray(), api(pdf, "%PDF").crossedFirst.post.form("a b"))
        assertEquals(Pet("Rex"), api(json, rex).crossedFirst.post.formAcceptingJson("a b"))
    }

    @Test
    fun anOptionalBodyIsLeftOutByTheMethodsOfTheResponseMediaTypes(): Unit = runBlocking {
        assertSent(listOf(json), null, null, sentWithBody { crossedOptional.post.json() })
        assertSent(listOf(pdf), null, null, sentWithBody { crossedOptional.post.pdf() })
        assertSent(listOf(json), json, tomSent, sentWithBody { crossedOptional.post.json(tom) })
        assertSent(listOf(json), xml, tomSent, sentWithBody { crossedOptional.post.xml(tom) })
        assertSent(listOf(pdf), xml, tomSent, sentWithBody { crossedOptional.post.xmlAcceptingPdf(tom) })
        assertSent(listOf(pdf), null, null, sentWithBody { crossedOptional.post.jsonAcceptingPdf(null) })
        assertNull(sent { crossedOptional.post.pdf() }.body)
    }

    // Some response media types give one type.

    @Test
    fun theMediaTypesOfOneTypeAreOneMethodNextToTheOther(): Unit = runBlocking {
        assertEquals(listOf(json, xml), sent { grouped.get.jsonOrXml() }.accepted)
        assertEquals(listOf(pdf), sent { grouped.get.pdf() }.accepted)
        for (contentType in listOf(json, xml)) assertEquals(Pet("Rex"), api(contentType, rex).grouped.get.jsonOrXml())
        assertContentEquals("%PDF".encodeToByteArray(), api(pdf, "%PDF").grouped.get.pdf())

        assertEquals(listOf(json, "text/plain"), sent { groupedStrings.get.jsonOrTextPlain() }.accepted)
        assertEquals("a", api(json, "\"a\"").groupedStrings.get.jsonOrTextPlain())
        assertEquals("\"a\"", api("text/plain", "\"a\"").groupedStrings.get.jsonOrTextPlain())
        assertEquals(listOf(pdf), sent { groupedStrings.get.pdf() }.accepted)
    }

    @Test
    fun theInlineTypeSeveralMediaTypesShareIsReadFromEach(): Unit = runBlocking {
        for (contentType in listOf(json, xml)) {
            assertEquals(GroupedInline.Get.Response(a = "x"), api(contentType, """{"a":"x"}""").groupedInline.get.jsonOrXml())
            assertEquals(TwoGroups.Get.JsonXmlResponse(a = "x"), api(contentType, """{"a":"x"}""").twoGroups.get.jsonOrXml())
        }
        assertEquals(GroupedInline.Get.YamlResponse(b = 1), api("application/yaml", """{"b":1}""").groupedInline.get.yaml())
        assertEquals(listOf("application/yaml"), sent { groupedInline.get.yaml() }.accepted)

        assertEquals(listOf("application/yaml", "application/cbor"), sent { twoGroups.get.yamlOrCbor() }.accepted)
        for (contentType in listOf("application/yaml", "application/cbor")) {
            assertEquals(TwoGroups.Get.CborYamlResponse(b = 1), api(contentType, """{"b":1}""").twoGroups.get.yamlOrCbor())
        }
    }

    @Test
    fun theSealedResponsesOfTwoMethodsShareTheCaseOfAnotherStatus(): Unit = runBlocking {
        assertEquals(listOf(json, xml), sent { groupedStatuses.get.jsonOrXml() }.accepted)
        assertEquals(listOf("text/csv"), sent { groupedStatuses.get.textCsv() }.accepted)
        assertEquals(GroupedStatuses.Get.Response.Ok(Pet("Rex")), api(xml, rex).groupedStatuses.get.jsonOrXml())
        assertEquals(GroupedStatuses.Get.TextCsvResponse.Ok("a,b"), api("text/csv", "a,b").groupedStatuses.get.textCsv())
        val notFound = GroupedStatuses.Get.NotFound("gone")
        assertEquals(notFound, api(json, "\"gone\"", HttpStatusCode.NotFound).groupedStatuses.get.jsonOrXml())
        assertEquals(notFound, api(json, "\"gone\"", HttpStatusCode.NotFound).groupedStatuses.get.textCsv())
    }

    @Test
    fun aGroupOfResponseMediaTypesIsNamedAfterAllOfThemAfterAccepting(): Unit = runBlocking {
        val text = listOf("text/plain", "text/csv")
        assertSent(listOf(json), json, tomSent, sentWithBody { groupedCrossed.post.json(tom) })
        assertSent(listOf(json), xml, tomSent, sentWithBody { groupedCrossed.post.xml(tom) })
        assertSent(text, json, tomSent, sentWithBody { groupedCrossed.post.jsonAcceptingTextPlainOrTextCsv(tom) })
        assertSent(text, xml, tomSent, sentWithBody { groupedCrossed.post.xmlAcceptingTextPlainOrTextCsv(tom) })
        for (contentType in text) {
            assertEquals("a,b", api(contentType, "a,b").groupedCrossed.post.xmlAcceptingTextPlainOrTextCsv(tom))
        }
    }
}
