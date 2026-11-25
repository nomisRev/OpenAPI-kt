package io.github.nomisrev.render.test.client.parameter.name.without.identifier

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlin.String

public class Upload internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      field0: String,
      field1: String,
      name: String,
    ) {
      val response = __client.post("upload") {
        setBody(MultiPartFormDataContent(formData {
          append("", field0)
          append("--", field1)
          append("name", name)
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
