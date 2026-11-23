package io.github.nomisrev.render.test.client.parameter.name.collisions

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlin.collections.List

public class Variants internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(body: List<String>, requestType: String? = null) {
      val response = __client.post("variants") {
        if (requestType != null) {
          this.url.encodedParameters.append("requestType", requestType.encodeURLParameter())
        }
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun xml(body: List<String>, requestType: String? = null) {
      val response = __client.post("variants") {
        if (requestType != null) {
          this.url.encodedParameters.append("requestType", requestType.encodeURLParameter())
        }
        contentType(ContentType.Application.Xml)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
