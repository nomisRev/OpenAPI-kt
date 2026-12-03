package io.github.nomisrev.render.test.client.media.type.parameters

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType

public class Operations internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: Pet): Pet {
      val response = __client.post("operations") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType("application", "vnd.api+json").withParameter("ext", "https://jsonapi.org/ext/atomic"))
        contentType(ContentType("application", "vnd.api+json").withParameter("ext", "https://jsonapi.org/ext/atomic"))
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }
}
