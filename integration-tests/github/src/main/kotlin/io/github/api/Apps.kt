package io.github.api

import io.github.model.BasicError
import io.github.model.Integration
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLParameter
import kotlin.String

public class Apps internal constructor(
  private val __client: HttpClient,
) {
  public fun appSlug(appSlug: String): AppSlugPath = AppSlugPath(__client, appSlug)

  public class AppSlugPath internal constructor(
    private val __client: HttpClient,
    private val _appSlug: String,
  ) {
    public val `get`: Get = Get(__client, _appSlug)

    public class Get internal constructor(
      private val __client: HttpClient,
      private val _appSlug: String,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("apps/${checkedPathSegment(this._appSlug.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: Integration?,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
