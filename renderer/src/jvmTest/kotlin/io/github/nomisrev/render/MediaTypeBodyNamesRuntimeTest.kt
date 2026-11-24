package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.media.type.body.names.AccessToken
import io.github.nomisrev.render.test.client.media.type.body.names.Api
import io.github.nomisrev.render.test.client.media.type.body.names.ClickMeter
import io.github.nomisrev.render.test.client.media.type.body.names.Conversion
import io.github.nomisrev.render.test.client.media.type.body.names.Different
import io.github.nomisrev.render.test.client.media.type.body.names.Equal
import io.github.nomisrev.render.test.client.media.type.body.names.EveryMediaType
import io.github.nomisrev.render.test.client.media.type.body.names.Lists
import io.github.nomisrev.render.test.client.media.type.body.names.OneOfOrMultipart
import io.github.nomisrev.render.test.client.media.type.body.names.OneOfOrText
import io.github.nomisrev.render.test.client.media.type.body.names.OneOfTwice
import io.github.nomisrev.render.test.client.media.type.body.names.Pet
import io.github.nomisrev.render.test.client.media.type.body.names.RefOrXml
import io.github.nomisrev.render.test.client.media.type.body.names.RemoveBg
import io.github.nomisrev.render.test.client.media.type.body.names.SharedEnum
import io.github.nomisrev.render.test.client.media.type.body.names.SharedOutside
import io.github.nomisrev.render.test.client.media.type.body.names.Shops
import io.github.nomisrev.render.test.client.media.type.body.names.Shutterstock
import io.github.nomisrev.render.test.client.media.type.body.names.Three
import io.github.nomisrev.render.test.client.media.type.body.names.Token
import io.github.nomisrev.render.test.client.media.type.body.names.TwoShared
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
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/media-type-body-names` golden: the method of every request media type takes the type
 * of its own body and sends it as that media type. In particular the two different objects of `/different` are each
 * sent by their own method, `a` as JSON and `b` as XML.
 */
class MediaTypeBodyNamesRuntimeTest {
    private class Recorded(val contentType: ContentType?, val body: ByteArray?)

    private val requests = mutableListOf<Recorded>()

    private val api =
        Api(HttpClient(MockEngine { request ->
            requests += Recorded(
                contentType = request.body.contentType,
                body = if (request.body is OutgoingContent.NoContent) null else request.body.toByteArray(),
            )
            if (request.url.encodedPath.endsWith("last")) {
                respond("""{"b":7}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            } else {
                respond("", HttpStatusCode.NoContent)
            }
        }) {
            install(ContentNegotiation) {
                json()
                // No XML or YAML format is on the test classpath: the JSON text under `application/xml` shows the
                // media type the method sent, and the type it sent.
                register(ContentType.Application.Xml, KotlinxSerializationConverter(Json))
                register(ContentType.parse("application/yaml"), KotlinxSerializationConverter(Json))
                register(ContentType.parse("application/cbor"), KotlinxSerializationConverter(Json))
            }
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

    /** [contentType] is the whole `Content-Type`, parameters included. */
    private fun assertSent(contentType: String, body: String, request: Recorded) {
        assertEquals(contentType, request.contentType?.toString())
        assertEquals(body, request.body?.decodeToString())
    }

    private fun assertMultipart(expected: List<Pair<String, String>>, request: Recorded) {
        assertEquals("multipart/form-data", request.contentType?.withoutParameters()?.toString())
        assertEquals(expected, multipartParts(requireNotNull(request.body)))
    }

    @Test
    fun theOneObjectIsSentAsJsonAndAsXml(): Unit = runBlocking {
        api.equal.post.json(Equal.Post.Body(a = "x"))
        assertSent("application/json", """{"a":"x"}""", request())

        api.equal.post.xml(Equal.Post.Body(a = "x"))
        assertSent("application/xml", """{"a":"x"}""", request())
    }

    @Test
    fun theObjectOfEachMediaTypeIsSentByItsOwnMethod(): Unit = runBlocking {
        api.different.post.json(Different.Post.JsonBody(a = "x"))
        assertSent("application/json", """{"a":"x"}""", request())

        api.different.post.xml(Different.Post.XmlBody(b = 1))
        assertSent("application/xml", """{"b":1}""", request())
    }

    @Test
    fun theEnumOfTheObjectIsTheEnumOfTheMultipartField(): Unit = runBlocking {
        val size: RemoveBg.Post.Body.Size = RemoveBg.Post.Body.Size.Full
        api.removeBg.post.json(RemoveBg.Post.Body(size = size, imageUrl = "u"))
        assertSent("application/json", """{"size":"full","image_url":"u"}""", request())

        api.removeBg.post.multipart(size = size, imageFile = "abc".encodeToByteArray())
        assertMultipart(listOf("size" to "full", "image_file" to "abc"), request())
    }

    @Test
    fun theFormOfAComponentTakesTheEnumOfThatComponent(): Unit = runBlocking {
        api.clickMeter.post.json(Conversion(name = "n", protocol = Conversion.Protocol.Https))
        assertSent("application/json", """{"name":"n","protocol":"https"}""", request())

        api.clickMeter.post.form("n", protocol = Conversion.Protocol.Https)
        assertSent("application/x-www-form-urlencoded", "name=n&protocol=https", request())
        // The type of the generated operation is its own check: it declares no enum.
        assertEquals(emptyList(), ClickMeter.Post::class.nestedClasses.toList())
    }

    @Test
    fun theInlineFormNextToAComponentDeclaresItsEnum(): Unit = runBlocking {
        api.shutterstock.post.json(AccessToken(code = "c"))
        assertSent("application/json", """{"code":"c"}""", request())

        api.shutterstock.post.form(grantType = Shutterstock.Post.Body.GrantType.RefreshToken)
        assertSent("application/x-www-form-urlencoded", "grant_type=refresh_token", request())
    }

    @Test
    fun theFormAndTheObjectWithOtherTypesEachSendTheirOwn(): Unit = runBlocking {
        val realm = Token.Post.Body.Realm.Customer
        api.token.post.json(Token.Post.JsonBody(expires = true, realm = realm, scope = Token.Post.JsonBody.Scope.Licenses))
        assertSent("application/json", """{"expires":true,"realm":"customer","scope":"licenses"}""", request())

        api.token.post.form(
            expires = Token.Post.FormBody.Expires.False,
            realm = realm,
            scope = Token.Post.FormBody.Scope.Purchases,
        )
        assertSent("application/x-www-form-urlencoded", "expires=false&realm=customer&scope=purchases", request())
    }

    @Test
    fun eachInlineCaseOfTheOneOfIsSentAsJson(): Unit = runBlocking {
        api.oneOfOrText.post.json(OneOfOrText.Post.A(a = "x"))
        assertSent("application/json", """{"a":"x"}""", request())

        api.oneOfOrText.post.json(OneOfOrText.Post.B(b = 1))
        assertSent("application/json", """{"b":1}""", request())

        api.oneOfOrText.post.textPlain("q")
        assertSent("text/plain; charset=UTF-8", "q", request())
    }

    @Test
    fun theOneOfNextToAMultipartFormWithInlineTypes(): Unit = runBlocking {
        api.oneOfOrMultipart.post.json(OneOfOrMultipart.Post.A(a = "x"))
        assertSent("application/json", """{"a":"x"}""", request())

        api.oneOfOrMultipart.post.json(OneOfOrMultipart.Post.B(b = 1))
        assertSent("application/json", """{"b":1}""", request())

        api.oneOfOrMultipart.post.multipart(
            kind = OneOfOrMultipart.Post.Body.Kind.Receipt,
            meta = OneOfOrMultipart.Post.Body.Meta(note = "n"),
        )
        assertMultipart(listOf("kind" to "receipt", "meta" to """{"note":"n"}"""), request())
    }

    @Test
    fun theInlineObjectOfTheMediaTypeThatIsNotTheDefaultOne(): Unit = runBlocking {
        api.refOrXml.post.json(Pet("Rex"))
        assertSent("application/json", """{"name":"Rex"}""", request())

        api.refOrXml.post.xml(RefOrXml.Post.Body(a = "x"))
        assertSent("application/xml", """{"a":"x"}""", request())
    }

    @Test
    fun twoMediaTypesWithOneObjectNextToAThirdWithAnother(): Unit = runBlocking {
        api.three.post.json(Three.Post.Body(a = "x"))
        assertSent("application/json", """{"a":"x"}""", request())

        api.three.post.xml(Three.Post.Body(a = "x"))
        assertSent("application/xml", """{"a":"x"}""", request())

        api.three.post.yaml(Three.Post.YamlBody(b = 1))
        assertSent("application/yaml", """{"b":1}""", request())
    }

    @Test
    fun theSharedBodyAndTheBodyOfOneMediaTypeHaveOneEnum(): Unit = runBlocking {
        val body = SharedEnum.Post.Body(
            realm = SharedEnum.Post.Body.Realm.Customer,
            scope = SharedEnum.Post.Body.Scope.Licenses,
            a = "x",
        )
        api.sharedEnum.post.json(body)
        assertSent("application/json", """{"realm":"customer","scope":"licenses","a":"x"}""", request())

        api.sharedEnum.post.xml(body)
        assertSent("application/xml", """{"realm":"customer","scope":"licenses","a":"x"}""", request())

        api.sharedEnum.post.yaml(body)
        assertSent("application/yaml", """{"realm":"customer","scope":"licenses","a":"x"}""", request())

        api.sharedEnum.post.cbor(
            SharedEnum.Post.CborBody(
                realm = SharedEnum.Post.Body.Realm.Contributor,
                scope = SharedEnum.Post.CborBody.Scope.Purchases,
                b = 1,
            )
        )
        assertSent("application/cbor", """{"realm":"contributor","scope":"purchases","b":1}""", request())
    }

    @Test
    fun theEnumOfTwoBodiesNextToTheSharedBodyIsDeclaredInIt(): Unit = runBlocking {
        api.sharedOutside.post.json(SharedOutside.Post.Body(a = "x"))
        assertSent("application/json", """{"a":"x"}""", request())

        api.sharedOutside.post.xml(SharedOutside.Post.Body(a = "x"))
        assertSent("application/xml", """{"a":"x"}""", request())

        api.sharedOutside.post.yaml(SharedOutside.Post.YamlBody(mode = SharedOutside.Post.Body.Mode.Fast, b = 1))
        assertSent("application/yaml", """{"mode":"fast","b":1}""", request())

        api.sharedOutside.post.cbor(SharedOutside.Post.CborBody(mode = SharedOutside.Post.Body.Mode.Slow, c = 2))
        assertSent("application/cbor", """{"mode":"slow","c":2}""", request())
    }

    @Test
    fun twoSharedObjectsAreEachSentByTheMethodsOfTheirMediaTypes(): Unit = runBlocking {
        api.twoShared.post.json(TwoShared.Post.JsonXmlBody(a = "x"))
        assertSent("application/json", """{"a":"x"}""", request())

        api.twoShared.post.xml(TwoShared.Post.JsonXmlBody(a = "x"))
        assertSent("application/xml", """{"a":"x"}""", request())

        api.twoShared.post.yaml(TwoShared.Post.CborYamlBody(b = 1))
        assertSent("application/yaml", """{"b":1}""", request())

        api.twoShared.post.cbor(TwoShared.Post.CborYamlBody(b = 1))
        assertSent("application/cbor", """{"b":1}""", request())
    }

    @Test
    fun theObjectOfEveryMediaTypeIsSentAsJson(): Unit = runBlocking {
        api.everyMediaType.post.json(EveryMediaType.Post.JsonBody(a = "x"))
        assertSent("application/json", """{"a":"x"}""", request())

        api.everyMediaType.post.any(EveryMediaType.Post.AnyBody(b = 1))
        assertSent("application/json", """{"b":1}""", request())
    }

    @Test
    fun theListsOfTwoMediaTypesHaveOneItem(): Unit = runBlocking {
        val items = listOf(Lists.Post.Item(a = "x"))
        api.lists.post.json(items)
        assertSent("application/json", """[{"a":"x"}]""", request())

        api.lists.post.xml(items)
        assertSent("application/xml", """[{"a":"x"}]""", request())
    }

    @Test
    fun theCasesOfTwoOneOfBodiesAreSentByTheMethodOfTheirMediaType(): Unit = runBlocking {
        api.oneOfTwice.post.json(OneOfTwice.Post.JsonA(a = "x"))
        assertSent("application/json", """{"a":"x"}""", request())

        api.oneOfTwice.post.json(OneOfTwice.Post.B(b = 1))
        assertSent("application/json", """{"b":1}""", request())

        api.oneOfTwice.post.xml(OneOfTwice.Post.XmlA(a = 2))
        assertSent("application/xml", """{"a":2}""", request())

        api.oneOfTwice.post.xml(OneOfTwice.Post.B(b = 1))
        assertSent("application/xml", """{"b":1}""", request())

        api.oneOfTwice.post.xml(OneOfTwice.Post.C(c = "x"))
        assertSent("application/xml", """{"c":"x"}""", request())
    }

    @Test
    fun theOperationOfEachValueOfAnEnumPathParameterTakesTheTypesOfTheHolder(): Unit = runBlocking {
        api.shops.food.post.json(Shops.Kind.Post.JsonBody(a = "x"))
        assertSent("application/json", """{"a":"x"}""", request())

        api.shops.books.post.xml(Shops.Kind.Post.XmlBody(b = 1))
        assertSent("application/xml", """{"b":1}""", request())
    }

    @Test
    fun aReferenceIntoTheXmlBodyIsReadAsTheClassOfThatBody(): Unit = runBlocking {
        val last: Different.Post.XmlBody = api.last.get()
        assertEquals(Different.Post.XmlBody(b = 7), last)
    }

    @Test
    fun oneMediaTypeTakesItsBodyAsArguments(): Unit = runBlocking {
        api.single.post(a = "x")
        assertSent("application/xml", """{"a":"x"}""", request())
    }
}
