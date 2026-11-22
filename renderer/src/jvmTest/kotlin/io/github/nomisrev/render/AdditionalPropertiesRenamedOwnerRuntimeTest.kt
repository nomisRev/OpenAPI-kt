package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.additional.properties.renamed.owner.Api
import io.github.nomisrev.render.test.client.additional.properties.renamed.owner.Bodies
import io.github.nomisrev.render.test.client.additional.properties.renamed.owner.Cases
import io.github.nomisrev.render.test.client.additional.properties.renamed.owner.Items
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Runtime check for the `client/additional-properties-renamed-owner` golden: an object that is rendered under
 * another name than the one of its context reads its known properties and its additional properties of an inline
 * type, and writes them back.
 */
class AdditionalPropertiesRenamedOwnerRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun api(status: HttpStatusCode, body: String): Api =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun theItemOfAResponseArrayReadsItsAdditionalProperties(): Unit = runBlocking {
        val wire = """[{"x":"1","k":{"a":"v"}}]"""
        val items: List<Items.Post.Item> = api(HttpStatusCode.OK, wire).items.post()
        assertEquals(
            listOf(Items.Post.Item(x = "1", additional = mapOf("k" to Items.Post.Item.AdditionalProperties(a = "v")))),
            items,
        )
        assertEquals(wire, Json.encodeToString(ListSerializer(Items.Post.Item.serializer()), items))
    }

    @Test
    fun theItemOfAResponseArrayWithoutAdditionalProperties(): Unit = runBlocking {
        val wire = """[{"x":"1"}]"""
        val items = api(HttpStatusCode.OK, wire).items.post()
        assertEquals(listOf(Items.Post.Item(x = "1")), items)
        assertEquals(wire, Json.encodeToString(ListSerializer(Items.Post.Item.serializer()), items))
    }

    @Test
    fun theResponseCaseReadsItsAdditionalProperties(): Unit = runBlocking {
        val wire = """{"x":"1","k":{"a":"v"}}"""
        val ok = assertIs<Cases.Post.Response.Ok>(api(HttpStatusCode.OK, wire).cases.post())
        assertEquals(
            Cases.Post.Response.Ok(
                x = "1",
                additional = mapOf("k" to Cases.Post.Response.Ok.AdditionalProperties(a = "v")),
            ),
            ok,
        )
        assertEquals(wire, Json.encodeToString(Cases.Post.Response.Ok.serializer(), ok))
    }

    @Test
    fun theOtherResponseCaseIsStillRead(): Unit = runBlocking {
        val default =
            assertIs<Cases.Post.Response.Default>(api(HttpStatusCode.BadRequest, """{"m":"no"}""").cases.post())
        assertEquals(HttpStatusCode.BadRequest, default.status)
        assertEquals(Cases.Post.Response.DefaultBody(m = "no"), default.value)
    }

    @Test
    fun theCaseOfAnOverloadedBodySendsItsAdditionalProperties(): Unit = runBlocking {
        val wire = """{"y":"1","k":{"a":"v"}}"""
        val open = Bodies.Post.Open(y = "1", additional = mapOf("k" to Bodies.Post.Open.AdditionalProperties(a = "v")))
        api(HttpStatusCode.OK, "").bodies.post(open)
        val body = assertIs<TextContent>(requests.single().body)
        assertEquals(ContentType.Application.Json, body.contentType.withoutParameters())
        assertEquals(wire, body.text)
        assertEquals(open, Json.decodeFromString(Bodies.Post.Open.serializer(), wire))
    }
}
