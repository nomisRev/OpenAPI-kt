package io.github.nomisrev.render.test.client.trailing.slash.path.owner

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

public class Orders internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public val slash: Slash = Slash(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke() {
      val response = __client.post("orders")
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun json(body: Body? = null) {
      val response = __client.post("orders") {
        body?.let {
          contentType(ContentType.Application.Json)
          setBody(it)
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun xml(body: Body? = null) {
      val response = __client.post("orders") {
        body?.let {
          contentType(ContentType.Application.Xml)
          setBody(it)
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Body(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val a: String? = null,
    )
  }

  public class Slash internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val response = __client.post("orders/")
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      public suspend fun json(body: Body? = null) {
        val response = __client.post("orders/") {
          body?.let {
            contentType(ContentType.Application.Json)
            setBody(it)
          }
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      public suspend fun xml(body: Body? = null) {
        val response = __client.post("orders/") {
          body?.let {
            contentType(ContentType.Application.Xml)
            setBody(it)
          }
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Body(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val b: String? = null,
      )
    }
  }
}
