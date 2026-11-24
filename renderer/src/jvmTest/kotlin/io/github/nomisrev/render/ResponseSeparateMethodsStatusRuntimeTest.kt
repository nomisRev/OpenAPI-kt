package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.response.separate.methods.Api
import io.github.nomisrev.render.test.client.response.separate.methods.Pets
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
 * Runtime check for the `client/response-separate-methods` golden: its `404` declares an integer as JSON and a string
 * as `application/scim+json`, and a response of either media type is read.
 */
class ResponseSeparateMethodsStatusRuntimeTest {
    private fun api(contentType: String, body: String, status: HttpStatusCode): Api =
        Api(HttpClient(MockEngine { respond(body, status, headersOf(HttpHeaders.ContentType, contentType)) }) {
            install(ContentNegotiation) {
                json()
                register(ContentType("application", "scim+json"), KotlinxSerializationConverter(Json))
                register(ContentType("application", "problem+json"), KotlinxSerializationConverter(Json))
            }
        })

    @Test
    fun aNotFoundOfEitherDeclaredMediaTypeIsRead(): Unit = runBlocking {
        assertEquals<Any>(
            Pets.PetIdPath.Get.Response.JsonNotFound(7),
            api("application/json", "7", HttpStatusCode.NotFound).pets.petId("1").get(),
        )
        assertEquals<Any>(
            Pets.PetIdPath.Get.Response.ScimJsonNotFound("gone"),
            api("application/scim+json", "\"gone\"", HttpStatusCode.NotFound).pets.petId("1").get(),
        )
        // A `Content-Type` the status does not declare is read as its JSON body.
        assertEquals<Any>(
            Pets.PetIdPath.Get.Response.JsonNotFound(7),
            api("application/problem+json", "7", HttpStatusCode.NotFound).pets.petId("1").get(),
        )
    }
}
