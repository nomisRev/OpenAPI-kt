package io.github.nomisrev.render.test.client.response.collection.element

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
import kotlin.collections.Map
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

public class Different internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("different") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        201 -> Response.Created(response.body())
        202 -> Response.Accepted(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Item(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val a: String? = null,
      )

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Item2(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val b: Long? = null,
      )

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Value(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val a: String? = null,
      )

      public data class Ok(
        public val `value`: List<Item>,
      ) : Response

      public data class Created(
        public val `value`: List<Item2>,
      ) : Response

      public data class Accepted(
        public val `value`: Map<String, Value>,
      ) : Response
    }
  }
}
