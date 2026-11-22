package io.github.nomisrev.render.test.client.body.kind.clash

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
import kotlin.String

public class FormOrMultipartOptional internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke() {
      val response = __client.post("form-or-multipart-optional")
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun xWwwFormUrlencoded(name: String, note: String? = null) {
      val response = __client.post("form-or-multipart-optional") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          append("name", name)
          if (note != null) {
            append("note", note)
          }
        }.formUrlEncode())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun multipartFormData(name: String, note: String? = null) {
      val response = __client.post("form-or-multipart-optional") {
        setBody(MultiPartFormDataContent(formData {
          append("name", name)
          if (note != null) {
            append("note", note)
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
