package io.github.nomisrev.render.test.client.parameter.name.without.identifier

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
import kotlin.String

public class Form internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      field1: String,
      field2: String,
      field0: String,
      name: String,
    ) {
      val response = __client.post("form") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          append("", field1)
          append("...", field2)
          append("field0", field0)
          append("name", name)
        }.formUrlEncode())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
