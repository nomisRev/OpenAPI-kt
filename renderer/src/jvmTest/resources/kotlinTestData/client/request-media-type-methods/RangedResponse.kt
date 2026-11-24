package io.github.nomisrev.render.test.client.request.media.type.methods

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
import kotlin.ByteArray
import kotlin.String

public class RangedResponse internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun imageJson(body: Pet): ByteArray {
      val response = __client.post("ranged-response") {
        `header`(HttpHeaders.Accept, ContentType("image", "*"))
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun imageForm(name: String): ByteArray {
      val response = __client.post("ranged-response") {
        `header`(HttpHeaders.Accept, ContentType("image", "*"))
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          append("name", name)
        }.formUrlEncode())
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun anyJson(body: Pet): ByteArray {
      val response = __client.post("ranged-response") {
        `header`(HttpHeaders.Accept, ContentType("*", "*"))
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun anyForm(name: String): ByteArray {
      val response = __client.post("ranged-response") {
        `header`(HttpHeaders.Accept, ContentType("*", "*"))
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          append("name", name)
        }.formUrlEncode())
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }
}
