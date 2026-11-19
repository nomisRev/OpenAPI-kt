package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.nullable.item.parameters.oas30.Api as Api30
import io.github.nomisrev.render.test.client.nullable.item.parameters.oas30.Status as Status30
import io.github.nomisrev.render.test.client.nullable.item.parameters.oas30.Search as Search30
import io.github.nomisrev.render.test.client.nullable.item.parameters.oas30.Count as Count30
import io.github.nomisrev.render.test.client.nullable.item.parameters.oas30.Labels as Labels30
import io.github.nomisrev.render.test.client.nullable.item.parameters.oas31.Api as Api31
import io.github.nomisrev.render.test.client.nullable.item.parameters.oas31.Status as Status31
import io.github.nomisrev.render.test.client.nullable.item.parameters.oas31.Search as Search31
import io.github.nomisrev.render.test.client.nullable.item.parameters.oas31.Count as Count31
import io.github.nomisrev.render.test.client.nullable.item.parameters.oas31.Labels as Labels31
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.parseUrlEncodedParameters
import io.ktor.util.flattenEntries
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/nullable-item-parameters-oas30` and `-oas31` goldens: an array parameter or form field
 * of nullable items, generated with non-null items, sends each item as its wire value in the layout of its style.
 */
private object NullableItemParametersRuntimeTest

/** The `client/nullable-item-parameters-oas30` golden: see [NullableItemParametersRuntimeTest]. */
class NullableItemParametersOas30RuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api = Api30(HttpClient(MockEngine { request ->
        requests += request
        respond("", HttpStatusCode.NoContent)
    }))

    @Test
    fun queryHeaderAndCookieArraysSendTheirItemsAndLeaveOutNull(): Unit = runBlocking {
        api.search.get(
            tags = listOf("a b", null, "c"),
            ids = listOf(1, null, 2),
            statuses = listOf(Status30.Open, null, Status30.Closed),
            levels = listOf(null, Search30.Get.Levels.Low, Search30.Get.Levels.High),
            counts = listOf(Count30(3), null, Count30(4)),
            filter = mapOf("k" to "v", "gone" to null),
            xTags = listOf("x", null, "y"),
            xFilter = mapOf("a" to 1, "b" to null),
            session = listOf(null, 7),
            labels = Labels30(listOf(null, "l")),
        )
        val sent = requests.single()
        assertEquals(
            "tags=a%20b&tags=c&ids=1,2&statuses=open&statuses=closed&levels=low%20high&counts=3%7C4&k=v&labels=l",
            sent.url.encodedQuery,
        )
        assertEquals("x,y", sent.headers["X-Tags"])
        assertEquals("a,1", sent.headers["X-Filter"])
        assertEquals("session=7", sent.headers[HttpHeaders.Cookie])
    }

    /** Only `null` items, or values, are sent as an empty array, or map, is: left out, as an absent one. */
    @Test
    fun onlyNullItemsAreSentAsAnEmptyArrayAndAnAbsentOneIsLeftOut(): Unit = runBlocking {
        val onlyNulls = listOf(null)
        api.search.get(
            tags = onlyNulls, ids = onlyNulls, statuses = onlyNulls, levels = onlyNulls, counts = onlyNulls,
            filter = mapOf("k" to null), xTags = onlyNulls, xFilter = mapOf("k" to null), session = onlyNulls,
        )
        api.search.get(
            tags = emptyList(), ids = emptyList(), statuses = emptyList(), levels = emptyList(), counts = emptyList(),
            filter = emptyMap(), xTags = emptyList(), xFilter = emptyMap(), session = emptyList(),
        )
        api.search.get()
        requests.forEach { sent ->
            assertEquals("", sent.url.encodedQuery)
            assertEquals(null, sent.headers["X-Tags"])
            assertEquals(null, sent.headers["X-Filter"])
            assertEquals(null, sent.headers[HttpHeaders.Cookie])
        }
    }

    @Test
    fun aPathArrayIsItsNonNullItems(): Unit = runBlocking {
        api.items.ids(listOf(1, null, 2)).get()
        api.matrix.ids(listOf(null, 1, 2)).get()
        api.items.ids(listOf(null)).get()
        api.items.ids(emptyList()).get()
        assertEquals(
            listOf("/items/1,2", "/matrix/;ids=1;ids=2", "/items/", "/items/"),
            requests.map { it.url.encodedPath },
        )
    }

    private fun formBody(): String =
        (requests.last().body as OutgoingContent.ByteArrayContent).bytes().decodeToString()

    @Test
    fun aFormArrayFieldSendsItsItemsAndLeavesOutNull(): Unit = runBlocking {
        api.forms.post(
            tags = listOf("a", null, "b"),
            counts = listOf(Count30(300), null, Count30(600)),
            statuses = listOf(null, Status30.Closed),
            joined = listOf(1, null, 2),
        )
        assertEquals(
            listOf("tags" to "a", "tags" to "b", "counts" to "300", "counts" to "600", "statuses" to "closed", "joined" to "1,2"),
            formBody().parseUrlEncodedParameters().flattenEntries(),
        )
    }

    /** A form field of only `null` items is sent as the empty array is: left out, as an absent one. */
    @Test
    fun aFormArrayFieldOfOnlyNullItemsIsSentAsAnEmptyOne(): Unit = runBlocking {
        api.forms.post(tags = listOf(null), counts = listOf(null), statuses = listOf(null), joined = listOf(null))
        val onlyNulls = formBody()
        api.forms.post(tags = emptyList(), counts = emptyList(), statuses = emptyList(), joined = emptyList())
        assertEquals(formBody(), onlyNulls)
        assertEquals("", onlyNulls)
        api.forms.post()
        assertEquals("", formBody())
    }
}

/** The `client/nullable-item-parameters-oas31` golden: see [NullableItemParametersRuntimeTest]. */
class NullableItemParametersOas31RuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api = Api31(HttpClient(MockEngine { request ->
        requests += request
        respond("", HttpStatusCode.NoContent)
    }))

    @Test
    fun queryHeaderAndCookieArraysSendTheirItemsAndLeaveOutNull(): Unit = runBlocking {
        api.search.get(
            tags = listOf("a b", null, "c"),
            ids = listOf(1, null, 2),
            statuses = listOf(Status31.Open, null, Status31.Closed),
            levels = listOf(null, Search31.Get.Levels.Low, Search31.Get.Levels.High),
            counts = listOf(Count31(3), null, Count31(4)),
            filter = mapOf("k" to "v", "gone" to null),
            xTags = listOf("x", null, "y"),
            xFilter = mapOf("a" to 1, "b" to null),
            session = listOf(null, 7),
            labels = Labels31(listOf(null, "l")),
        )
        val sent = requests.single()
        assertEquals(
            "tags=a%20b&tags=c&ids=1,2&statuses=open&statuses=closed&levels=low%20high&counts=3%7C4&k=v&labels=l",
            sent.url.encodedQuery,
        )
        assertEquals("x,y", sent.headers["X-Tags"])
        assertEquals("a,1", sent.headers["X-Filter"])
        assertEquals("session=7", sent.headers[HttpHeaders.Cookie])
    }

    /** Only `null` items, or values, are sent as an empty array, or map, is: left out, as an absent one. */
    @Test
    fun onlyNullItemsAreSentAsAnEmptyArrayAndAnAbsentOneIsLeftOut(): Unit = runBlocking {
        val onlyNulls = listOf(null)
        api.search.get(
            tags = onlyNulls, ids = onlyNulls, statuses = onlyNulls, levels = onlyNulls, counts = onlyNulls,
            filter = mapOf("k" to null), xTags = onlyNulls, xFilter = mapOf("k" to null), session = onlyNulls,
        )
        api.search.get(
            tags = emptyList(), ids = emptyList(), statuses = emptyList(), levels = emptyList(), counts = emptyList(),
            filter = emptyMap(), xTags = emptyList(), xFilter = emptyMap(), session = emptyList(),
        )
        api.search.get()
        requests.forEach { sent ->
            assertEquals("", sent.url.encodedQuery)
            assertEquals(null, sent.headers["X-Tags"])
            assertEquals(null, sent.headers["X-Filter"])
            assertEquals(null, sent.headers[HttpHeaders.Cookie])
        }
    }

    @Test
    fun aPathArrayIsItsNonNullItems(): Unit = runBlocking {
        api.items.ids(listOf(1, null, 2)).get()
        api.matrix.ids(listOf(null, 1, 2)).get()
        api.items.ids(listOf(null)).get()
        api.items.ids(emptyList()).get()
        assertEquals(
            listOf("/items/1,2", "/matrix/;ids=1;ids=2", "/items/", "/items/"),
            requests.map { it.url.encodedPath },
        )
    }

    private fun formBody(): String =
        (requests.last().body as OutgoingContent.ByteArrayContent).bytes().decodeToString()

    @Test
    fun aFormArrayFieldSendsItsItemsAndLeavesOutNull(): Unit = runBlocking {
        api.forms.post(
            tags = listOf("a", null, "b"),
            counts = listOf(Count31(300), null, Count31(600)),
            statuses = listOf(null, Status31.Closed),
            joined = listOf(1, null, 2),
        )
        assertEquals(
            listOf("tags" to "a", "tags" to "b", "counts" to "300", "counts" to "600", "statuses" to "closed", "joined" to "1,2"),
            formBody().parseUrlEncodedParameters().flattenEntries(),
        )
    }

    /** A form field of only `null` items is sent as the empty array is: left out, as an absent one. */
    @Test
    fun aFormArrayFieldOfOnlyNullItemsIsSentAsAnEmptyOne(): Unit = runBlocking {
        api.forms.post(tags = listOf(null), counts = listOf(null), statuses = listOf(null), joined = listOf(null))
        val onlyNulls = formBody()
        api.forms.post(tags = emptyList(), counts = emptyList(), statuses = emptyList(), joined = emptyList())
        assertEquals(formBody(), onlyNulls)
        assertEquals("", onlyNulls)
        api.forms.post()
        assertEquals("", formBody())
    }
}
