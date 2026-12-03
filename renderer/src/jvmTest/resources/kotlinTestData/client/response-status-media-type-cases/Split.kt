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
import kotlin.ByteArray
import kotlin.String

public class Split internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(): JsonResponse {
      val response = __client.get("split") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        `header`(HttpHeaders.Accept, ContentType("application", "problem+json").withParameter("q", "0.9"))
        `header`(HttpHeaders.Accept, ContentType.Text.Plain.withParameter("q", "0.9"))
      }
      return when (response.status.value) {
        200 -> JsonResponse.Ok(response.body())
        404 -> NotFound(response.body())
        500 -> run {
          val ct = response.contentType()
          when {
            ct?.match(ContentType.Application.Json) == true -> JsonInternalServerError(response.body())
            ct?.match(ContentType.Text.Plain) == true -> TextPlainInternalServerError(response.body())
            else -> JsonInternalServerError(response.body())
          }
        }
        else -> throw ResponseException(response, "")
      }
    }

    public suspend fun pdf(): PdfResponse {
      val response = __client.get("split") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Pdf)
        `header`(HttpHeaders.Accept, ContentType.Application.Json.withParameter("q", "0.9"))
        `header`(HttpHeaders.Accept, ContentType("application", "problem+json").withParameter("q", "0.9"))
        `header`(HttpHeaders.Accept, ContentType.Text.Plain.withParameter("q", "0.9"))
      }
      return when (response.status.value) {
        200 -> PdfResponse.Ok(response.body())
        404 -> NotFound(response.body())
        500 -> run {
          val ct = response.contentType()
          when {
            ct?.match(ContentType.Application.Json) == true -> JsonInternalServerError(response.body())
            ct?.match(ContentType.Text.Plain) == true -> TextPlainInternalServerError(response.body())
            else -> JsonInternalServerError(response.body())
          }
        }
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface JsonResponse {
      public data class Ok(
        public val `value`: Pet,
      ) : JsonResponse
    }

    public sealed interface PdfResponse {
      public data class Ok(
        public val `value`: ByteArray,
      ) : PdfResponse
    }

    public data class NotFound(
      public val `value`: Problem,
    ) : JsonResponse,
        PdfResponse

    public data class JsonInternalServerError(
      public val `value`: Problem,
    ) : JsonResponse,
        PdfResponse

    public data class TextPlainInternalServerError(
      public val `value`: String,
    ) : JsonResponse,
        PdfResponse
  }
}
