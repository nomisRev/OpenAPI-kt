package io.github.nomisrev.render.test.client.response.collection.element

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

public class AnyOfDefault internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("anyOfDefault") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        else -> Response.Default(response.status, response.body())
      }
    }

    public sealed interface Response {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Item(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val a: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val b: Long? = null,
      )

      public data class Ok(
        public val `value`: List<Item>,
      ) : Response

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class DefaultBody(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val m: String? = null,
      )

      public data class Default(
        public val status: HttpStatusCode,
        public val `value`: DefaultBody,
      ) : Response
    }
  }
}
