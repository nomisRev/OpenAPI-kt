package io.github.nomisrev.render.test.client.media.type.body.names

import io.github.nomisrev.render.test.client.media.type.body.names.multipart.FilePart
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.ByteArray
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class RemoveBg internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(body: Body) {
      val response = __client.post("remove-bg") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun multipart(size: Body.Size? = null, imageFile: ByteArray? = null) {
      val response = __client.post("remove-bg") {
        setBody(MultiPartFormDataContent(formData {
          if (size != null) {
            append("size", size.value)
          }
          if (imageFile != null) {
            append("image_file", imageFile)
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun multipartFiles(size: Body.Size? = null, imageFile: FilePart? = null) {
      val response = __client.post("remove-bg") {
        setBody(MultiPartFormDataContent(formData {
          if (size != null) {
            append("size", size.value)
          }
          if (imageFile != null) {
            imageFile.appendTo(this, "image_file")
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Body(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val size: Size? = null,
      @SerialName("image_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val imageUrl: String? = null,
    ) {
      @Serializable
      public enum class Size(
        public val `value`: String,
      ) {
        @SerialName("auto")
        Auto("auto"),
        @SerialName("full")
        Full("full"),
        ;
      }
    }
  }
}
