package io.github.nomisrev.render.test.client.operations.body.multipart

import io.github.nomisrev.render.test.client.operations.body.multipart.multipart.FilePart
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlin.ByteArray
import kotlin.String

public class Files internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(`file`: ByteArray, purpose: String) {
      val response = __client.post("files") {
        setBody(MultiPartFormDataContent(formData {
          append("file", file)
          append("purpose", purpose)
        }))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
    }

    public suspend fun multipartFiles(`file`: FilePart, purpose: String) {
      val response = __client.post("files") {
        setBody(MultiPartFormDataContent(formData {
          file.appendTo(this, "file")
          append("purpose", purpose)
        }))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
    }
  }
}
