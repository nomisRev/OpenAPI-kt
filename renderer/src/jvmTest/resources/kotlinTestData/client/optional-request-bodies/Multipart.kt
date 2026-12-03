package io.github.nomisrev.render.test.client.optional.request.bodies

import io.github.nomisrev.render.test.client.optional.request.bodies.multipart.FilePart
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlin.ByteArray
import kotlin.String

public class Multipart internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public val put: Put = Put(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke() {
      val response = __client.post("multipart")
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend operator fun invoke(`file`: ByteArray, note: String? = null) {
      val response = __client.post("multipart") {
        setBody(MultiPartFormDataContent(formData {
          append("file", file)
          if (note != null) {
            append("note", note)
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun multipartFiles(`file`: FilePart, note: String? = null) {
      val response = __client.post("multipart") {
        setBody(MultiPartFormDataContent(formData {
          file.appendTo(this, "file")
          if (note != null) {
            append("note", note)
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }

  public class Put internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(`file`: ByteArray, note: String? = null) {
      val response = __client.put("multipart") {
        setBody(MultiPartFormDataContent(formData {
          append("file", file)
          if (note != null) {
            append("note", note)
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun multipartFiles(`file`: FilePart, note: String? = null) {
      val response = __client.put("multipart") {
        setBody(MultiPartFormDataContent(formData {
          file.appendTo(this, "file")
          if (note != null) {
            append("note", note)
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
