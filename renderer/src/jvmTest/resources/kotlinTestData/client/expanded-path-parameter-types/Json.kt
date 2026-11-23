package io.github.nomisrev.render.test.client.expanded.path.parameter.types

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode

public class Json internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(type: Format.Post.Body.Type? = null) {
      val response = __client.post("json") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          if (type != null) {
            append("type", type.value)
          }
        }.formUrlEncode())
      }
      if (response.status.value != 200) throw ResponseException(response, "")
    }
  }
}
