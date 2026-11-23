package io.github.nomisrev.render.test.client.request.media.type.methods

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.String

public class OptionalOneOf internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke() {
      val response = __client.post("optional-one-of")
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun json(body: Query) {
      val response = __client.post("optional-one-of") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun json(body: InfluxQlQuery) {
      val response = __client.post("optional-one-of") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun textPlain(body: String? = null) {
      val response = __client.post("optional-one-of") {
        body?.let {
          contentType(ContentType.Text.Plain)
          setBody(it)
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
