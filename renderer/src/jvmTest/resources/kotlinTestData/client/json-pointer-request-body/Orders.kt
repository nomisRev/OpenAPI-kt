package io.github.nomisrev.render.test.client.json.pointer.request.body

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
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

public class Orders internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public val draft: Draft = Draft(__client)

  public val last: Last = Last(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      item: String? = null,
      quantity: Long? = null,
      recipient: Recipient? = null,
    ) {
      val response = __client.post("orders") {
        contentType(ContentType.Application.Json)
        setBody(Body(item = item, quantity = quantity, recipient = recipient))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    public data class Recipient(
      public val name: String,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    internal data class Body(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val item: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val quantity: Long? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val recipient: Recipient? = null,
    )
  }

  public class Draft internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        item: String? = null,
        quantity: Long? = null,
        recipient: Recipient? = null,
      ) {
        val response = __client.post("orders/draft") {
          contentType(ContentType.Application.Json)
          setBody(Body(item = item, quantity = quantity, recipient = recipient))
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @Serializable
      public data class Recipient(
        public val name: String,
      )

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      internal data class Body(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val item: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val quantity: Long? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val recipient: Recipient? = null,
      )
    }
  }

  public class Last internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("orders/last") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Response(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val item: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val quantity: Long? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val recipient: Recipient? = null,
      ) {
        @Serializable
        public data class Recipient(
          public val name: String,
        )
      }
    }
  }
}
