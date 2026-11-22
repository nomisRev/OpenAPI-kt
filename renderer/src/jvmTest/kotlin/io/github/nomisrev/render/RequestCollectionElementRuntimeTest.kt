package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.request.collection.element.A
import io.github.nomisrev.render.test.client.request.collection.element.Api
import io.github.nomisrev.render.test.client.request.collection.element.Enums
import io.github.nomisrev.render.test.client.request.collection.element.JsonTypes
import io.github.nomisrev.render.test.client.request.collection.element.Maps
import io.github.nomisrev.render.test.client.request.collection.element.MediaTypes
import io.github.nomisrev.render.test.client.request.collection.element.Nested
import io.github.nomisrev.render.test.client.request.collection.element.Optional
import io.github.nomisrev.render.test.client.request.collection.element.Required
import io.github.nomisrev.render.test.client.request.collection.element.ResponseDifferent
import io.github.nomisrev.render.test.client.request.collection.element.ResponseEqual
import io.github.nomisrev.render.test.client.request.collection.element.ResponseSealed
import io.github.nomisrev.render.test.client.request.collection.element.ResponseSealedEqual
import io.github.nomisrev.render.test.client.request.collection.element.Taken
import io.github.nomisrev.render.test.client.request.collection.element.Unions
import io.github.nomisrev.render.test.client.request.collection.element.WithForm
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Runtime check for the `client/request-collection-element` golden: a request body that is a list of an inline object,
 * enum or union is sent as the JSON array of the elements the caller gives, of the type the operation declares for the
 * element, `Item` or `Value`. A body that is an inline object is sent as that object.
 */
class RequestCollectionElementRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun api(response: String = "", status: HttpStatusCode = HttpStatusCode.NoContent) =
        Api(HttpClient(MockEngine { request ->
            requests += request
            respond(response, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun sent(contentType: ContentType = ContentType.Application.Json): String {
        val body = assertIs<TextContent>(requests.single().body)
        assertEquals(contentType, body.contentType.withoutParameters())
        return body.text
    }

    @Test
    fun anArrayOfAnInlineObjectIsSentAsAnArray(): Unit = runBlocking {
        api().required.post(listOf(Required.Post.Item("x"), Required.Post.Item()))
        assertEquals("""[{"a":"x"},{}]""", sent())
    }

    @Test
    fun anOptionalArrayIsSentAsAnArray(): Unit = runBlocking {
        api().optional.post(listOf(Optional.Post.Item("x")))
        assertEquals("""[{"a":"x"}]""", sent())
    }

    @Test
    fun anOptionalArrayThatIsNotGivenSendsNoBody(): Unit = runBlocking {
        api().optional.post()
        assertEquals(0L, requests.single().body.contentLength)
        assertEquals(null, requests.single().body.contentType)
    }

    @Test
    fun anArrayOfArraysAndAnArrayOfMapsKeepEveryLevel(): Unit = runBlocking {
        api().nested.post(listOf(listOf(Nested.Post.Item("x"), Nested.Post.Item("y")), emptyList()))
        assertEquals("""[[{"a":"x"},{"a":"y"}],[]]""", sent())
        requests.clear()
        api().maps.post(listOf(mapOf("k" to Maps.Post.Value("x"))))
        assertEquals("""[{"k":{"a":"x"}}]""", sent())
    }

    @Test
    fun anArrayOfAnInlineEnumIsSentAsAnArray(): Unit = runBlocking {
        api().enums.post(listOf(Enums.Post.Item.X, Enums.Post.Item.Y))
        assertEquals("""["x","y"]""", sent())
    }

    @Test
    fun anArrayOfAnInlineUnionIsSentAsAnArray(): Unit = runBlocking {
        api().unions.post(listOf(Unions.Post.Item.A("x"), Unions.Post.Item.B(1)))
        assertEquals("""[{"a":"x"},{"b":1}]""", sent())
    }

    @Test
    fun anArrayOfAComponentIsSentAsAnArray(): Unit = runBlocking {
        api().refs.post(listOf(A("x")))
        assertEquals("""[{"a":"x"}]""", sent())
    }

    @Test
    fun anArrayUnderTwoMediaTypesIsSentAsTheOneAsked(): Unit = runBlocking {
        api().mediaTypes.post(listOf(MediaTypes.Post.Item("x")), MediaTypes.Post.RequestType.Json)
        assertEquals("""[{"a":"x"}]""", sent())
        requests.clear()
        api().jsonTypes.post(listOf(JsonTypes.Post.Item("x")), JsonTypes.Post.RequestType.Json)
        assertEquals("""[{"a":"x"}]""", sent())
        requests.clear()
        api().jsonTypes.post(listOf(JsonTypes.Post.Item("x")), JsonTypes.Post.RequestType.VndApiJson)
        assertEquals("""[{"a":"x"}]""", sent(ContentType("application", "vnd.api+json")))
    }

    @Test
    fun anArrayNextToAFormIsSentAsAnArrayAndTheFormAsAForm(): Unit = runBlocking {
        api().withForm.post(listOf(WithForm.Post.Item("x")))
        assertEquals("""[{"a":"x"}]""", sent())
        requests.clear()
        api().withForm.post(a = "x")
        assertEquals("a=x", sent(ContentType.Application.FormUrlEncoded))
    }

    @Test
    fun anArrayNextToAResponseListOfADifferentObjectHasATypeForEach(): Unit = runBlocking {
        val response = api("""[{"b":1}]""", HttpStatusCode.OK)
            .responseDifferent.post(listOf(ResponseDifferent.Post.Item("x")))
        assertEquals("""[{"a":"x"}]""", sent())
        assertEquals<Any?>(listOf(ResponseDifferent.Post.Item2(1)), response)
    }

    @Test
    fun anArrayNextToAResponseListOfAnEqualObjectSharesItsType(): Unit = runBlocking {
        val response = api("""[{"a":"y"}]""", HttpStatusCode.OK).responseEqual.post(listOf(ResponseEqual.Post.Item("x")))
        assertEquals("""[{"a":"x"}]""", sent())
        assertEquals<Any?>(listOf(ResponseEqual.Post.Item("y")), response)
    }

    @Test
    fun anArrayNextToASealedResponseHasItsOwnElement(): Unit = runBlocking {
        val response = api("""[{"b":1}]""", HttpStatusCode.OK).responseSealed.post(listOf(ResponseSealed.Post.Item("x")))
        assertEquals("""[{"a":"x"}]""", sent())
        assertEquals<Any?>(ResponseSealed.Post.Response.Ok(listOf(ResponseSealed.Post.Response.Item(1))), response)
    }

    @Test
    fun anArrayNextToASealedResponseOfAnEqualObjectSharesItsType(): Unit = runBlocking {
        val response = api("""[{"a":"y"}]""", HttpStatusCode.OK)
            .responseSealedEqual.post(listOf(ResponseSealedEqual.Post.Item("x")))
        assertEquals("""[{"a":"x"}]""", sent())
        assertEquals<Any?>(ResponseSealedEqual.Post.Response.Ok(listOf(ResponseSealedEqual.Post.Item("y"))), response)
    }

    @Test
    fun anArrayInAnOperationThatDeclaresAnItemForAParameterIsSent(): Unit = runBlocking {
        api().taken.post(listOf(Taken.Post.Item2("x")), Taken.Post.Item.P)
        assertEquals("""[{"a":"x"}]""", sent())
        assertEquals("p", requests.single().url.parameters["item"])
    }

    @Test
    fun aBodyThatIsAnInlineObjectIsSentAsThatObject(): Unit = runBlocking {
        api().flattened.post(a = "x")
        assertEquals("""{"a":"x"}""", sent())
    }
}
