package io.github.nomisrev.render.test.client.body.kind.clash

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
import kotlin.String
import kotlinx.serialization.json.JsonPrimitive

public class TextJsonOrForm internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: String, requestType: RequestType) {
      val response = __client.post("text-json-or-form") {
        contentType(requestType.contentType)
        when (requestType) {
          RequestType.TextPlain -> setBody(body)
          RequestType.Json -> setBody(JsonPrimitive(body))
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun xWwwFormUrlencoded(text: String) {
      val response = __client.post("text-json-or-form") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          append("text", text)
        }.formUrlEncode())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public enum class RequestType(
      public val contentType: ContentType,
    ) {
      TextPlain(ContentType.Text.Plain),
      Json(ContentType.Application.Json),
      ;
    }
  }
}
