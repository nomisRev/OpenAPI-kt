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

public class EveryMediaType internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(body: JsonBody) {
      val response = __client.post("every-media-type") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun any(body: AnyBody) {
      val response = __client.post("every-media-type") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class JsonBody(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val a: String? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class AnyBody(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val b: Long? = null,
    )
  }
}
