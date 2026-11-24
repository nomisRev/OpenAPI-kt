package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.response.status.media.type.cases.Api
import io.github.nomisrev.render.test.client.response.status.media.type.cases.Default
import io.github.nomisrev.render.test.client.response.status.media.type.cases.Different
import io.github.nomisrev.render.test.client.response.status.media.type.cases.Inline
import io.github.nomisrev.render.test.client.response.status.media.type.cases.Only
import io.github.nomisrev.render.test.client.response.status.media.type.cases.Pet
import io.github.nomisrev.render.test.client.response.status.media.type.cases.Problem
import io.github.nomisrev.render.test.client.response.status.media.type.cases.Range
import io.github.nomisrev.render.test.client.response.status.media.type.cases.Same
import io.github.nomisrev.render.test.client.response.status.media.type.cases.Split
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.KotlinxSerializationConverter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/response-status-media-type-cases` golden (`ResponseStatusMediaTypeCasesSpec`): a
 * response of a status that is no success status is read into the case of its `Content-Type`, for every media type
 * the document declares.
 */
class ResponseStatusMediaTypeCasesRuntimeTest {
    /** An api whose every request is answered with [body] as [contentType]. */
    private fun api(contentType: String, body: String, status: HttpStatusCode = HttpStatusCode.NotFound): Api =
        Api(HttpClient(MockEngine { respond(body, status, headersOf(HttpHeaders.ContentType, contentType)) }) {
            install(ContentNegotiation) {
                json()
                register(ContentType("application", "scim+json"), KotlinxSerializationConverter(Json))
                register(ContentType("application", "problem+json"), KotlinxSerializationConverter(Json))
            }
        })

    private val problem = """{"detail":"gone"}"""

    @Test
    fun aNotFoundOfEachDeclaredMediaTypeIsItsCase(): Unit = runBlocking {
        assertEquals<Any>(Different.Get.Response.JsonNotFound(Problem("gone")), api("application/json", problem).different.get())
        // A string as JSON is a JSON string, as text it is the text.
        assertEquals<Any>(Different.Get.Response.ScimJsonNotFound("gone"), api("application/scim+json", "\"gone\"").different.get())
        assertEquals<Any>(Different.Get.Response.ScimJsonNotFound("gone"), api("text/plain", "gone").different.get())
        assertEquals<Any>(Different.Get.Response.Ok(Pet("Rex")), api("application/json", """{"name":"Rex"}""", HttpStatusCode.OK).different.get())
    }

    @Test
    fun mediaTypesOfOneTypeAreOneCase(): Unit = runBlocking {
        for (contentType in listOf("application/json", "application/problem+json")) {
            assertEquals<Any>(Same.Get.Response.NotFound(Problem("gone")), api(contentType, problem).same.get())
        }
    }

    @Test
    fun aRangeOfStatusesIsTheCaseOfItsMediaType(): Unit = runBlocking {
        val gone = HttpStatusCode.Gone
        assertEquals<Any>(Range.Get.Response.JsonStatus4XX(gone, Problem("gone")), api("application/json", problem, gone).range.get())
        assertEquals<Any>(Range.Get.Response.TextPlainStatus4XX(gone, "gone"), api("text/plain", "gone", gone).range.get())
    }

    @Test
    fun defaultIsTheCaseOfItsMediaType(): Unit = runBlocking {
        val gone = HttpStatusCode.Gone
        assertEquals<Any>(Default.Get.Response.JsonDefault(gone, Problem("gone")), api("application/json", problem, gone).default.get())
        assertEquals<Any>(Default.Get.Response.TextPlainDefault(gone, "gone"), api("text/plain", "gone", gone).default.get())
    }

    @Test
    fun aStatusOfTwoTypesThatIsTheOnlyResponseIsReadByItsMediaType(): Unit = runBlocking {
        assertEquals<Any>(Only.Get.Response.JsonNotFound(Problem("gone")), api("application/json", problem).only.get())
        assertEquals<Any>(Only.Get.Response.TextPlainNotFound("gone"), api("text/plain", "gone").only.get())
    }

    @Test
    fun theCaseOfAnInlineObjectIsReadAsTheObject(): Unit = runBlocking {
        assertEquals<Any>(Inline.Get.Response.JsonNotFound("gone"), api("application/json", """{"message":"gone"}""").inline.get())
        assertEquals<Any>(Inline.Get.Response.TextPlainNotFound("gone"), api("text/plain", "gone").inline.get())
    }

    @Test
    fun everyMethodOfAResponseMediaTypeReadsTheSameCases(): Unit = runBlocking {
        val error = HttpStatusCode.InternalServerError
        for (contentType in listOf("application/json", "application/problem+json")) {
            assertEquals<Any>(Split.Get.NotFound(Problem("gone")), api(contentType, problem).split.get.json())
            assertEquals<Any>(Split.Get.NotFound(Problem("gone")), api(contentType, problem).split.get.pdf())
        }
        assertEquals<Any>(Split.Get.JsonInternalServerError(Problem("gone")), api("application/json", problem, error).split.get.pdf())
        assertEquals<Any>(Split.Get.TextPlainInternalServerError("gone"), api("text/plain", "gone", error).split.get.json())
    }
}
