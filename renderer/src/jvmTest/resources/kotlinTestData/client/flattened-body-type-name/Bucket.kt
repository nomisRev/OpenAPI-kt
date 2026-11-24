package io.github.nomisrev.render.test.client.flattened.body.type.name

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Bucket internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(delete: Delete, bodyDelete: BodyDelete) {
      val response = __client.post("bucket") {
        this.url.encodedParameters.append("delete", delete.value.encodeURLParameter())
        contentType(ContentType.Application.Json)
        setBody(Body(delete = bodyDelete))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    public enum class Delete(
      public val `value`: String,
    ) {
      @SerialName("true")
      True("true"),
      ;
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class BodyDelete(
      @SerialName("Quiet")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val quiet: Boolean? = null,
    )

    @Serializable
    internal data class Body(
      @SerialName("Delete")
      public val delete: BodyDelete,
    )
  }
}
