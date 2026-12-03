package io.github.nomisrev.render.test.client.request.media.type.methods

import io.github.nomisrev.render.test.client.request.media.type.methods.multipart.FilePart
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlin.ByteArray
import kotlin.String

public class MultipartRange internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun multipart2(body: ByteArray?) {
      val response = __client.post("multipart-range") {
        setBody(MultiPartFormDataContent(formData {
          if (body != null) {
            append("file", body)
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun multipart2Files(body: FilePart) {
      val response = __client.post("multipart-range") {
        setBody(MultiPartFormDataContent(formData {
          if (body != null) {
            body.appendTo(this, "file")
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun multipart(name: String) {
      val response = __client.post("multipart-range") {
        setBody(MultiPartFormDataContent(formData {
          append("name", name)
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
