package io.github.nomisrev.render.test.client.body.kind.clash

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

public class JsonOrXml internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: Pet, requestType: RequestType) {
      val response = __client.post("json-or-xml") {
        contentType(requestType.contentType)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public enum class RequestType(
      public val contentType: ContentType,
    ) {
      Json(ContentType.Application.Json),
      Xml(ContentType.Application.Xml),
      ;
    }
  }
}
