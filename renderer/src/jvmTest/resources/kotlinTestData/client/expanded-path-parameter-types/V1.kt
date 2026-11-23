package io.github.nomisrev.render.test.client.expanded.path.parameter.types

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

public class V1 internal constructor(
  private val __client: HttpClient,
) {
  public val payments: Payments = Payments(__client)

  public val bulk: Bulk = Bulk(__client)

  public class Payments internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun json(body: Service.Post.Body) {
        val response = __client.post("v1/payments") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      public suspend fun xml(body: Service.Post.Body) {
        val response = __client.post("v1/payments") {
          contentType(ContentType.Application.Xml)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class Bulk internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun json(body: Service.Post.Body) {
        val response = __client.post("v1/bulk") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      public suspend fun xml(body: Service.Post.Body) {
        val response = __client.post("v1/bulk") {
          contentType(ContentType.Application.Xml)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public object Service {
    public object Post {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Body(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val a: String? = null,
      )
    }
  }
}
