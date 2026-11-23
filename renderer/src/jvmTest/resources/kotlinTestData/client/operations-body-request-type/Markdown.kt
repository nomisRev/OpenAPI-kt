package io.github.nomisrev.render.test.client.operations.body.request.type

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.JsonConvertException
import kotlin.String
import kotlinx.serialization.json.JsonPrimitive

public class Markdown internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun jsonTextPlain(body: String): String {
      val response = __client.post("markdown") {
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        contentType(ContentType.Text.Plain)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") }
    }

    public suspend fun jsonTextXMarkdown(body: String): String {
      val response = __client.post("markdown") {
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        contentType(ContentType("text", "x-markdown"))
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") }
    }

    public suspend fun xmlTextPlain(body: String): String {
      val response = __client.post("markdown") {
        `header`(HttpHeaders.Accept, ContentType.Application.Xml)
        contentType(ContentType.Text.Plain)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun xmlTextXMarkdown(body: String): String {
      val response = __client.post("markdown") {
        `header`(HttpHeaders.Accept, ContentType.Application.Xml)
        contentType(ContentType("text", "x-markdown"))
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }
}
