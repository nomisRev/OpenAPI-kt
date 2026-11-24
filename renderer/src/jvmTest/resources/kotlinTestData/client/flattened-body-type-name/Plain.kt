package io.github.nomisrev.render.test.client.flattened.body.type.name

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Plain internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      delete: String,
      bodyDelete: Delete,
      response: Response? = null,
    ) {
      val response = __client.post("plain") {
        this.url.encodedParameters.append("delete", delete.encodeURLParameter())
        contentType(ContentType.Application.Json)
        setBody(Body(delete = bodyDelete, response = response))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Delete(
      @SerialName("Quiet")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val quiet: Boolean? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Response(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val code: Long? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    internal data class Body(
      @SerialName("Delete")
      public val delete: Delete,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val response: Response? = null,
    )
  }
}
