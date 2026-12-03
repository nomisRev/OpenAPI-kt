package io.github.nomisrev.render.test.client.response.status.media.type.cases

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlin.String

public class Range internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("range") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        `header`(HttpHeaders.Accept, ContentType.Text.Plain.withParameter("q", "0.9"))
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        in 400..499 -> run {
          val ct = response.contentType()
          when {
            ct?.match(ContentType.Application.Json) == true -> Response.JsonStatus4XX(response.status, response.body())
            ct?.match(ContentType.Text.Plain) == true -> Response.TextPlainStatus4XX(response.status, response.body())
            else -> Response.JsonStatus4XX(response.status, response.body())
          }
        }
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      public data class Ok(
        public val `value`: Pet,
      ) : Response

      public data class JsonStatus4XX(
        public val status: HttpStatusCode,
        public val `value`: Problem?,
      ) : Response

      public data class TextPlainStatus4XX(
        public val status: HttpStatusCode,
        public val `value`: String?,
      ) : Response
    }
  }
}
