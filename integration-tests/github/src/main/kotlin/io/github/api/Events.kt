package io.github.api

import io.github.model.BasicError
import io.github.model.Event
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Events internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
      val response = __client.get("events") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        if (perPage != null) {
          this.url.encodedParameters.append("per_page", perPage.toString())
        }
        if (page != null) {
          this.url.encodedParameters.append("page", page.toString())
        }
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        304 -> Response.NotModified
        403 -> Response.Forbidden(response.body())
        503 -> response.body<Response.ServiceUnavailable>()
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      public data class Ok(
        public val `value`: List<Event>,
      ) : Response

      public data object NotModified : Response

      public data class Forbidden(
        public val `value`: BasicError,
      ) : Response

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class ServiceUnavailable(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val code: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val message: String? = null,
        @SerialName("documentation_url")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val documentationUrl: String? = null,
      ) : Response
    }
  }
}
