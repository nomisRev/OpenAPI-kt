package io.github.nomisrev.render.test.client.response.status.media.type.cases

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlin.String

public class Default internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("default") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        `header`(HttpHeaders.Accept, ContentType.Text.Plain.withParameter("q", "0.9"))
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        else -> run {
          val ct = response.contentType()
          when {
            ct?.match(ContentType.Application.Json) == true -> Response.JsonDefault(response.status, response.body())
            ct?.match(ContentType.Text.Plain) == true -> Response.TextPlainDefault(response.status, response.body())
            else -> Response.JsonDefault(response.status, response.body())
          }
        }
      }
    }

    public sealed interface Response {
      public data class Ok(
        public val `value`: Pet,
      ) : Response

      public data class JsonDefault(
        public val status: HttpStatusCode,
        public val `value`: Problem,
      ) : Response

      public data class TextPlainDefault(
        public val status: HttpStatusCode,
        public val `value`: String,
      ) : Response
    }
  }
}
