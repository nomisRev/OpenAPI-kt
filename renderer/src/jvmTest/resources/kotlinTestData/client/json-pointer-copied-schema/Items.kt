package io.github.nomisrev.render.test.client.json.pointer.copied.schema

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Items internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(order: Order? = null): Response {
      val response = __client.get("items") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        if (order != null) {
          this.url.encodedParameters.append("order", order.value.encodeURLParameter())
        }
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        404 -> response.body<Response.NotFound>()
        else -> throw ResponseException(response, "")
      }
    }

    @Serializable
    public enum class Order(
      public val `value`: String,
    ) {
      @SerialName("asc")
      Asc("asc"),
      @SerialName("desc")
      Desc("desc"),
      ;
    }

    public sealed interface Response {
      public data class Ok(
        public val `value`: Tags,
      ) : Response

      @Serializable
      public data class NotFound(
        public val message: String,
      ) : Response
    }
  }

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(title: String) {
      val response = __client.post("items") {
        contentType(ContentType.Application.Json)
        setBody(Body(title = title))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    internal data class Body(
      public val title: String,
    )
  }
}
