package io.github.nomisrev.render.test.client.json.pointer.response.body

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

public class Orders internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val latest: Latest = Latest(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("orders") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        404 -> Response.NotFound(response.body())
        else -> Response.Default(response.status, response.body())
      }
    }

    public sealed interface Response {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class OkBody(
        public val id: String,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val lines: List<Lines>? = null,
      ) {
        @Serializable
        public data class Lines(
          public val sku: String,
        )
      }

      public data class Ok(
        public val `value`: OkBody,
      ) : Response

      @Serializable
      public data class NotFoundBody(
        public val message: String,
      )

      public data class NotFound(
        public val `value`: NotFoundBody,
      ) : Response

      @Serializable
      public data class DefaultBody(
        public val code: Long,
      )

      public data class Default(
        public val status: HttpStatusCode,
        public val `value`: DefaultBody,
      ) : Response
    }
  }

  public class Latest internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("orders/latest") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          404 -> Response.NotFound(response.body())
          else -> Response.Default(response.status, response.body())
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: Orders.Get.Response.OkBody,
        ) : Response

        public data class NotFound(
          public val `value`: Orders.Get.Response.NotFoundBody,
        ) : Response

        public data class Default(
          public val status: HttpStatusCode,
          public val `value`: Orders.Get.Response.DefaultBody,
        ) : Response
      }
    }
  }
}
