package io.github.nomisrev.render.test.client.flattened.body.type.name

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

public class Numbered internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke() {
      val response = __client.post("numbered")
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend operator fun invoke(bodyBody: BodyBody? = null, body: BodyBody2? = null) {
      val response = __client.post("numbered") {
        contentType(ContentType.Application.Json)
        setBody(Body(bodyBody = bodyBody, body = body))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class BodyBody(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val a: String? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class BodyBody2(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val b: Long? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    internal data class Body(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val bodyBody: BodyBody? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val body: BodyBody2? = null,
    )
  }
}
