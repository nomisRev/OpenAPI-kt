package io.github.nomisrev.render.test.client.response.media.type.methods

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders

public class Coverage internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(): JsonResponse {
      val response = __client.get("coverage") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> JsonResponse.Ok(response.body())
        201 -> JsonResponse.Created(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    public suspend fun xml(): XmlResponse {
      val response = __client.get("coverage") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Xml)
      }
      return when (response.status.value) {
        200 -> XmlResponse.Ok(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface JsonResponse {
      public data class Ok(
        public val `value`: Pet,
      ) : JsonResponse

      public data class Created(
        public val `value`: Pet,
      ) : JsonResponse
    }

    public sealed interface XmlResponse {
      public data class Ok(
        public val `value`: Pet,
      ) : XmlResponse
    }
  }
}
