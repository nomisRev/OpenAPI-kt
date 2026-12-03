package io.github.nomisrev.render.test.client.response.separate.methods

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import io.ktor.serialization.JsonConvertException
import kotlin.Int
import kotlin.String
import kotlinx.serialization.json.JsonPrimitive

public class Pets internal constructor(
  private val __client: HttpClient,
) {
  public fun petId(petId: String): PetIdPath = PetIdPath(__client, petId)

  public class PetIdPath internal constructor(
    private val __client: HttpClient,
    private val _petId: String,
  ) {
    public val `get`: Get = Get(__client, _petId)

    public class Get internal constructor(
      private val __client: HttpClient,
      private val _petId: String,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pets/${checkedPathSegment(this._petId.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          `header`(HttpHeaders.Accept, ContentType.Application.Xml)
          `header`(HttpHeaders.Accept, ContentType("application", "scim+json").withParameter("q", "0.9"))
        }
        return when (response.status.value) {
          200 -> Response.Ok(if (response.contentType()?.let { it.match(ContentType.Application.Json) || it.contentSubtype.endsWith("+json", ignoreCase = true) } == true) response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") } else response.body())
          404 -> run {
            val ct = response.contentType()
            when {
              ct?.match(ContentType.Application.Json) == true -> Response.JsonNotFound(response.body())
              ct?.match(ContentType("application", "scim+json")) == true -> Response.ScimJsonNotFound(response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") })
              else -> Response.JsonNotFound(response.body())
            }
          }
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: String,
        ) : Response

        public data class JsonNotFound(
          public val `value`: Int,
        ) : Response

        public data class ScimJsonNotFound(
          public val `value`: String,
        ) : Response
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
