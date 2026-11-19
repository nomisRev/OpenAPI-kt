package io.github.nomisrev.render.test.client.mixed.`enum`.component

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlinx.serialization.json.JsonPrimitive

public class Values internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      body: Loose,
      q: JsonPrimitive? = null,
      xTs: String? = null,
    ): Loose {
      val response = __client.post("values") {
        if (q != null) {
          this.url.encodedParameters.append("q", q.content.encodeURLParameter())
        }
        if (xTs != null) {
          `header`("X-Ts", xTs)
        }
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }
}
