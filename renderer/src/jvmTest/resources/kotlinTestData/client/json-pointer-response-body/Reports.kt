package io.github.nomisrev.render.test.client.json.pointer.response.body

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.String
import kotlinx.serialization.Serializable

public class Reports internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val latest: Latest = Latest(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(): JsonResponse {
      val response = __client.get("reports") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> JsonResponse.Ok(response.body())
        400 -> response.body<BadRequest>()
        else -> throw ResponseException(response, "")
      }
    }

    public suspend fun xml(): XmlResponse {
      val response = __client.get("reports") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Xml)
        `header`(HttpHeaders.Accept, ContentType.Application.Json.withParameter("q", "0.9"))
      }
      return when (response.status.value) {
        200 -> XmlResponse.Ok(response.body())
        400 -> response.body<BadRequest>()
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface JsonResponse {
      @Serializable
      public data class OkJsonBody(
        public val title: String,
      )

      public data class Ok(
        public val `value`: OkJsonBody,
      ) : JsonResponse
    }

    public sealed interface XmlResponse {
      public data class Ok(
        public val `value`: JsonResponse.OkJsonBody,
      ) : XmlResponse
    }

    @Serializable
    public data class BadRequest(
      public val message: String,
    ) : JsonResponse,
        XmlResponse
  }

  public class Latest internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Reports.Get.JsonResponse.OkJsonBody {
        val response = __client.get("reports/latest") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }
}
