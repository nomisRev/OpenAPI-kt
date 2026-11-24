package io.github.nomisrev.render.test.client.response.status.media.type.cases

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.String
import kotlinx.serialization.Serializable

public class Inline internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("inline")
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        404 -> run {
          val ct = response.contentType()
          when {
            ct?.match(ContentType.Application.Json) == true -> response.body<Response.JsonNotFound>()
            ct?.match(ContentType.Text.Plain) == true -> Response.TextPlainNotFound(response.body())
            else -> response.body<Response.JsonNotFound>()
          }
        }
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      public data class Ok(
        public val `value`: Pet,
      ) : Response

      @Serializable
      public data class JsonNotFound(
        public val message: String,
      ) : Response

      public data class TextPlainNotFound(
        public val `value`: String,
      ) : Response
    }
  }
}
