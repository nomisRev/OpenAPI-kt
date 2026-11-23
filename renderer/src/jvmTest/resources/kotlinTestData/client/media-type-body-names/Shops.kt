package io.github.nomisrev.render.test.client.media.type.body.names

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

public class Shops internal constructor(
  private val __client: HttpClient,
) {
  public val food: Food = Food(__client)

  public val books: Books = Books(__client)

  public class Food internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun json(body: Kind.Post.JsonBody) {
        val response = __client.post("shops/food") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      public suspend fun xml(body: Kind.Post.XmlBody) {
        val response = __client.post("shops/food") {
          contentType(ContentType.Application.Xml)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class Books internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun json(body: Kind.Post.JsonBody) {
        val response = __client.post("shops/books") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      public suspend fun xml(body: Kind.Post.XmlBody) {
        val response = __client.post("shops/books") {
          contentType(ContentType.Application.Xml)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public object Kind {
    public object Post {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class JsonBody(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val a: String? = null,
      )

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class XmlBody(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val b: Long? = null,
      )
    }
  }
}
