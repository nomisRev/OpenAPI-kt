package io.github.nomisrev.render.test.client.response.ranges

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.JsonConvertException
import kotlin.Int
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

public class Widgets internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(): JsonResponse {
      val response = __client.get("widgets") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        `header`(HttpHeaders.Accept, ContentType.Text.Plain.withParameter("q", "0.9"))
      }
      return when (response.status.value) {
        200 -> JsonResponse.Ok(response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") })
        in 200..299 -> if (response.status.value == 204) JsonResponse.Status2XX(response.status, null) else JsonResponse.Status2XX(response.status, response.body<JsonResponse.Status2XX.Body>())
        in 400..499 -> Status4XX(response.status)
        in 500..599 -> Status5XX(response.status, response.body<Status5XX.Body>())
        else -> Default(response.status, response.body())
      }
    }

    public suspend fun xml(): XmlResponse {
      val response = __client.get("widgets") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Xml)
        `header`(HttpHeaders.Accept, ContentType.Application.Json.withParameter("q", "0.9"))
        `header`(HttpHeaders.Accept, ContentType.Text.Plain.withParameter("q", "0.9"))
      }
      return when (response.status.value) {
        200 -> throw ResponseException(response, "")
        in 200..299 -> if (response.status.value == 204) XmlResponse.Status2XX(response.status, null) else XmlResponse.Status2XX(response.status, response.body())
        in 400..499 -> Status4XX(response.status)
        in 500..599 -> Status5XX(response.status, response.body<Status5XX.Body>())
        else -> Default(response.status, response.body())
      }
    }

    public sealed interface JsonResponse {
      public data class Ok(
        public val `value`: String,
      ) : JsonResponse

      public data class Status2XX(
        public val status: HttpStatusCode,
        public val `value`: Body?,
      ) : JsonResponse {
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Body(
          public val id: String,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val version: Int? = null,
        )
      }
    }

    public sealed interface XmlResponse {
      public data class Status2XX(
        public val status: HttpStatusCode,
        public val `value`: String?,
      ) : XmlResponse
    }

    public data class Status4XX(
      public val status: HttpStatusCode,
    ) : JsonResponse,
        XmlResponse

    public data class Status5XX(
      public val status: HttpStatusCode,
      public val `value`: Body?,
    ) : JsonResponse,
        XmlResponse {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Body(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val message: String? = null,
      )
    }

    public data class Default(
      public val status: HttpStatusCode,
      public val `value`: String,
    ) : JsonResponse,
        XmlResponse
  }
}
