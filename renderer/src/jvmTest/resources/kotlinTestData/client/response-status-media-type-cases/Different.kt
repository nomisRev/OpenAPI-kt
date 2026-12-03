package io.github.nomisrev.render.test.client.response.status.media.type.cases

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.JsonConvertException
import kotlin.String
import kotlinx.serialization.json.JsonPrimitive

public class Different internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("different") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        `header`(HttpHeaders.Accept, ContentType("application", "scim+json").withParameter("q", "0.9"))
        `header`(HttpHeaders.Accept, ContentType.Text.Plain.withParameter("q", "0.9"))
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        404 -> run {
          val ct = response.contentType()
          when {
            ct?.match(ContentType.Application.Json) == true -> Response.JsonNotFound(response.body())
            ct?.match(ContentType("application", "scim+json")) == true -> Response.ScimJsonNotFound(response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") })
            ct?.match(ContentType.Text.Plain) == true -> Response.ScimJsonNotFound(response.body())
            else -> Response.JsonNotFound(response.body())
          }
        }
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      public data class Ok(
        public val `value`: Pet,
      ) : Response

      public data class JsonNotFound(
        public val `value`: Problem,
      ) : Response

      public data class ScimJsonNotFound(
        public val `value`: String,
      ) : Response
    }
  }
}
