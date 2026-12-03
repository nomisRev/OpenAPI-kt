package io.github.nomisrev.render.test.client.request.media.type.methods

import io.github.nomisrev.render.test.client.request.media.type.methods.multipart.FilePart
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.ByteArray

public class BytesOrMultipart internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun octetStream(body: ByteArray) {
      val response = __client.post("bytes-or-multipart") {
        contentType(ContentType.Application.OctetStream)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun multipart(media: ByteArray? = null) {
      val response = __client.post("bytes-or-multipart") {
        setBody(MultiPartFormDataContent(formData {
          if (media != null) {
            append("media", media)
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun multipartFiles(media: FilePart? = null) {
      val response = __client.post("bytes-or-multipart") {
        setBody(MultiPartFormDataContent(formData {
          if (media != null) {
            media.appendTo(this, "media")
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
