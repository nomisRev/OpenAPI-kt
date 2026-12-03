package io.github.nomisrev.render.test.client.request.collection.element

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

public class ResponseSealed internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: List<Item>): Response {
      val response = __client.post("responseSealed") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        404 -> Response.NotFound
        else -> throw ResponseException(response, "")
      }
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Item(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val a: String? = null,
    )

    public sealed interface Response {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Item(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val b: Long? = null,
      )

      public data class Ok(
        public val `value`: List<Item>,
      ) : Response

      public data object NotFound : Response
    }
  }
}
