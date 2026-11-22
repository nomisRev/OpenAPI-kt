package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.response.collection.element.A
import io.github.nomisrev.render.test.client.response.collection.element.AnyOfDefault
import io.github.nomisrev.render.test.client.response.collection.element.AnyOfOnly
import io.github.nomisrev.render.test.client.response.collection.element.Api
import io.github.nomisrev.render.test.client.response.collection.element.B
import io.github.nomisrev.render.test.client.response.collection.element.Different
import io.github.nomisrev.render.test.client.response.collection.element.Enums
import io.github.nomisrev.render.test.client.response.collection.element.Equal
import io.github.nomisrev.render.test.client.response.collection.element.MapOnly
import io.github.nomisrev.render.test.client.response.collection.element.MapSecond
import io.github.nomisrev.render.test.client.response.collection.element.MediaTypes
import io.github.nomisrev.render.test.client.response.collection.element.NestedMapUnion
import io.github.nomisrev.render.test.client.response.collection.element.NestedUnion
import io.github.nomisrev.render.test.client.response.collection.element.Nullable
import io.github.nomisrev.render.test.client.response.collection.element.Objects
import io.github.nomisrev.render.test.client.response.collection.element.OneOfDefault
import io.github.nomisrev.render.test.client.response.collection.element.OneOfOnly
import io.github.nomisrev.render.test.client.response.collection.element.Range
import io.github.nomisrev.render.test.client.response.collection.element.RefUnion
import io.github.nomisrev.render.test.client.response.collection.element.Taken
import io.github.nomisrev.render.test.client.response.collection.element.Unions
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Runtime check for the `client/response-collection-element` golden: a response that is a list or a map of an inline
 * object, union or enum is decoded into the type the operation declares for the element, `Item` or `Value`.
 */
class ResponseCollectionElementRuntimeTest {
    private fun api(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        Api(HttpClient(MockEngine {
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun aListOfAnInlineUnionNextToADefaultIsDecoded(): Unit = runBlocking {
        val ok = assertIs<OneOfDefault.Get.Response.Ok>(api("""[{"a":"x"},{"b":1}]""").oneOfDefault.get())
        assertEquals(2, ok.value.size)
        assertEquals<Any?>(
            listOf(OneOfDefault.Get.Response.Item.A("x"), OneOfDefault.Get.Response.Item.B(1)),
            ok.value,
        )
        val default = api("""{"m":"x"}""", HttpStatusCode.BadRequest).oneOfDefault.get()
        assertEquals<Any?>(
            OneOfDefault.Get.Response.Default(HttpStatusCode.BadRequest, OneOfDefault.Get.Response.DefaultBody("x")),
            default,
        )
    }

    @Test
    fun aListOfAnInlineAnyOfOfObjectsNextToADefaultIsDecoded(): Unit = runBlocking {
        val ok = assertIs<AnyOfDefault.Get.Response.Ok>(api("""[{"a":"x"},{"b":1}]""").anyOfDefault.get())
        assertEquals<Any?>(
            listOf(AnyOfDefault.Get.Response.Item(a = "x"), AnyOfDefault.Get.Response.Item(b = 1)),
            ok.value,
        )
    }

    @Test
    fun aMapOfAnInlineObjectNextToASecondResponseIsDecoded(): Unit = runBlocking {
        val ok = assertIs<MapSecond.Get.Response.Ok>(api("""{"k":{"a":"x"}}""").mapSecond.get())
        assertEquals(setOf("k"), ok.value.keys)
        assertEquals<Any?>(mapOf("k" to MapSecond.Get.Response.Value("x")), ok.value)
        assertEquals<Any?>(MapSecond.Get.Response.NotFound, api("", HttpStatusCode.NotFound).mapSecond.get())
    }

    @Test
    fun aListOfAnInlineUnionAsTheOnlyResponseIsDecoded(): Unit = runBlocking {
        assertEquals<Any?>(
            listOf(OneOfOnly.Get.Item.A("x"), OneOfOnly.Get.Item.B(1)),
            api("""[{"a":"x"},{"b":1}]""").oneOfOnly.get(),
        )
        assertEquals<Any?>(
            listOf(AnyOfOnly.Get.Item(a = "x"), AnyOfOnly.Get.Item(b = 1)),
            api("""[{"a":"x"},{"b":1}]""").anyOfOnly.get(),
        )
    }

    @Test
    fun aMapOfAnInlineObjectAsTheOnlyResponseIsDecoded(): Unit = runBlocking {
        assertEquals<Any?>(mapOf("k" to MapOnly.Get.Value("x")), api("""{"k":{"a":"x"}}""").mapOnly.get())
    }

    @Test
    fun aListOfAnInlineObjectIsDecoded(): Unit = runBlocking {
        assertEquals<Any?>(listOf(Objects.Get.Item("x"), Objects.Get.Item()), api("""[{"a":"x"},{}]""").objects.get())
    }

    @Test
    fun aListOfAnInlineObjectOrNullIsDecoded(): Unit = runBlocking {
        assertEquals<Any?>(listOf(Nullable.Get.Item("x"), null), api("""[{"a":"x"},null]""").nullable.get())
    }

    @Test
    fun aListOfAnInlineEnumIsDecoded(): Unit = runBlocking {
        assertEquals<Any?>(listOf(Enums.Get.Item.X, Enums.Get.Item.Y), api("""["x","y"]""").enums.get())
    }

    @Test
    fun aListOfAnInlineUnionOfComponentsIsDecoded(): Unit = runBlocking {
        assertEquals<Any?>(
            listOf(RefUnion.Get.Item.CaseA(A("x")), RefUnion.Get.Item.CaseB(B(1))),
            api("""[{"a":"x"},{"b":1}]""").refUnion.get(),
        )
    }

    @Test
    fun aListOfListsAndAListOfMapsOfAnInlineUnionAreDecoded(): Unit = runBlocking {
        assertEquals<Any?>(
            listOf(listOf(NestedUnion.Get.Item.CaseDouble(1.5), NestedUnion.Get.Item.CaseString("x")), emptyList()),
            api("""[[1.5,"x"],[]]""").nestedUnion.get(),
        )
        assertEquals<Any?>(
            listOf(mapOf("k" to NestedMapUnion.Get.Value.CaseDouble(1.5), "l" to NestedMapUnion.Get.Value.CaseString("x"))),
            api("""[{"k":1.5,"l":"x"}]""").nestedMapUnion.get(),
        )
    }

    @Test
    fun casesWithDifferentElementsDecodeEachItsOwn(): Unit = runBlocking {
        assertEquals<Any?>(
            Different.Get.Response.Ok(listOf(Different.Get.Response.Item("x"))),
            api("""[{"a":"x"}]""").different.get(),
        )
        assertEquals<Any?>(
            Different.Get.Response.Created(listOf(Different.Get.Response.Item2(1))),
            api("""[{"b":1}]""", HttpStatusCode.Created).different.get(),
        )
        assertEquals<Any?>(
            Different.Get.Response.Accepted(mapOf("k" to Different.Get.Response.Value("x"))),
            api("""{"k":{"a":"x"}}""", HttpStatusCode.Accepted).different.get(),
        )
    }

    @Test
    fun casesWithDifferentUnionsDecodeEachItsOwn(): Unit = runBlocking {
        assertEquals<Any?>(
            Unions.Get.Response.Ok(listOf(Unions.Get.Response.Item.CaseA(A("x")), Unions.Get.Response.Item.CaseB(B(1)))),
            api("""[{"a":"x"},{"b":1}]""").unions.get(),
        )
        assertEquals<Any?>(
            Unions.Get.Response.Created(
                listOf(Unions.Get.Response.Item2.CaseDouble(1.5), Unions.Get.Response.Item2.CaseString("x")),
            ),
            api("""[1.5,"x"]""", HttpStatusCode.Created).unions.get(),
        )
        assertEquals<Any?>(
            Unions.Get.Response.Default(
                HttpStatusCode.BadRequest,
                mapOf("k" to Unions.Get.Response.Value.CaseB(B(1))),
            ),
            api("""{"k":{"b":1}}""", HttpStatusCode.BadRequest).unions.get(),
        )
    }

    @Test
    fun casesWithEqualElementsDecodeIntoTheTypeTheyShare(): Unit = runBlocking {
        assertEquals<Any?>(
            Equal.Get.Response.Ok(listOf(Equal.Get.Response.Item("x"))),
            api("""[{"a":"x"}]""").equal.get(),
        )
        assertEquals<Any?>(
            Equal.Get.Response.Created(listOf(Equal.Get.Response.Item("y"))),
            api("""[{"a":"y"}]""", HttpStatusCode.Created).equal.get(),
        )
    }

    @Test
    fun aListInARangeOfStatusesAndInOneOfTwoMediaTypesIsDecoded(): Unit = runBlocking {
        assertEquals<Any?>(
            Range.Get.Response.Status2XX(HttpStatusCode.Accepted, listOf(Range.Get.Response.Item("x"))),
            api("""[{"a":"x"}]""", HttpStatusCode.Accepted).range.get(),
        )
        assertEquals<Any?>(listOf(MediaTypes.Get.Item("x")), api("""[{"a":"x"}]""").mediaTypes.get.json())
    }

    @Test
    fun aListInAnOperationThatDeclaresAnItemForAParameterIsDecoded(): Unit = runBlocking {
        assertEquals<Any?>(listOf(Taken.Get.Item2("x")), api("""[{"a":"x"}]""").taken.get(Taken.Get.Item.P))
    }
}
