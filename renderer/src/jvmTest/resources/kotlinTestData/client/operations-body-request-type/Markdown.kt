package io.github.nomisrev.render.test.client.operations.body.request.type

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
    public suspend fun textPlain(body: String): String {
      val response = __client.post("markdown") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        `header`(HttpHeaders.Accept, ContentType.Application.Xml)
        contentType(ContentType.Text.Plain)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return if (response.contentType()?.let { it.match(ContentType.Application.Json) || it.contentSubtype.endsWith("+json", ignoreCase = true) } == true) response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") } else response.body()
    }

    public suspend fun textXMarkdown(body: String): String {
      val response = __client.post("markdown") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        `header`(HttpHeaders.Accept, ContentType.Application.Xml)
        contentType(ContentType("text", "x-markdown"))
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return if (response.contentType()?.let { it.match(ContentType.Application.Json) || it.contentSubtype.endsWith("+json", ignoreCase = true) } == true) response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") } else response.body()
    }
  }
}
