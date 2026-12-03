package io.github.nomisrev.render.test.client.response.`inline`.collection.items.multiple.statuses

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.Serializable

public class Items internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("items") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        201 -> Response.Created(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      @Serializable
      public data class Item(
        public val id: String,
      )

      @Serializable
      public data class Item2(
        public val name: String,
      )

      public data class Ok(
        public val `value`: List<Item>,
      ) : Response

      public data class Created(
        public val `value`: List<Item2>,
      ) : Response
    }
  }
}
