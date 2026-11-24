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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class SharedOutside internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(body: Body) {
      val response = __client.post("shared-outside") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun xml(body: Body) {
      val response = __client.post("shared-outside") {
        contentType(ContentType.Application.Xml)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun yaml(body: YamlBody) {
      val response = __client.post("shared-outside") {
        contentType(ContentType("application", "yaml"))
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun cbor(body: CborBody) {
      val response = __client.post("shared-outside") {
        contentType(ContentType("application", "cbor"))
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Body(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val a: String? = null,
    ) {
      @Serializable
      public enum class Mode(
        public val `value`: String,
      ) {
        @SerialName("fast")
        Fast("fast"),
        @SerialName("slow")
        Slow("slow"),
        ;
      }
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class YamlBody(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val mode: Body.Mode? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val b: Long? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class CborBody(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val mode: Body.Mode? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val c: Long? = null,
    )
  }
}
