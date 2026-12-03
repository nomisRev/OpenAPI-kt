package io.github.nomisrev.render.test.client.response.media.type.findings

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

public class NotFound internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("not-found") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        `header`(HttpHeaders.Accept, ContentType("application", "problem+json").withParameter("q", "0.9"))
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        404 -> Response.NotFound(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      public data class Ok(
        public val `value`: Pet,
      ) : Response

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class NotFoundBody(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val message: String? = null,
      )

      public data class NotFound(
        public val `value`: NotFoundBody,
      ) : Response
    }
  }
}
