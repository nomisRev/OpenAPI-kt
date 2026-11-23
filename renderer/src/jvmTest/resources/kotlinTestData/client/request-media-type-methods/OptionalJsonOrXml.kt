package io.github.nomisrev.render.test.client.request.media.type.methods

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

public class OptionalJsonOrXml internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke() {
      val response = __client.post("optional-json-or-xml")
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun json(body: Pet? = null) {
      val response = __client.post("optional-json-or-xml") {
        body?.let {
          contentType(ContentType.Application.Json)
          setBody(it)
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun xml(body: Pet? = null) {
      val response = __client.post("optional-json-or-xml") {
        body?.let {
          contentType(ContentType.Application.Xml)
          setBody(it)
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
