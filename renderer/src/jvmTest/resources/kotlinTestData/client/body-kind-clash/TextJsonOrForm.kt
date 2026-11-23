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
    public suspend fun textPlain(body: String) {
      val response = __client.post("text-json-or-form") {
        contentType(ContentType.Text.Plain)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun json(body: String) {
      val response = __client.post("text-json-or-form") {
        contentType(ContentType.Application.Json)
        setBody(JsonPrimitive(body))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun form(text: String) {
      val response = __client.post("text-json-or-form") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          append("text", text)
        }.formUrlEncode())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
