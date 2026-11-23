package io.github.nomisrev.render.test.client.request.media.type.methods

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`header`
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
import kotlin.String

public class Negotiated internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun jsonXml(body: Pet): Pet {
      val response = __client.post("negotiated") {
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        contentType(ContentType.Application.Xml)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun jsonForm(name: String): Pet {
      val response = __client.post("negotiated") {
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          append("name", name)
        }.formUrlEncode())
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun jsonMultipart(name: String): Pet {
      val response = __client.post("negotiated") {
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        setBody(MultiPartFormDataContent(formData {
          append("name", name)
        }))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun xmlXml(body: Pet): Pet {
      val response = __client.post("negotiated") {
        `header`(HttpHeaders.Accept, ContentType.Application.Xml)
        contentType(ContentType.Application.Xml)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun xmlForm(name: String): Pet {
      val response = __client.post("negotiated") {
        `header`(HttpHeaders.Accept, ContentType.Application.Xml)
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          append("name", name)
        }.formUrlEncode())
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun xmlMultipart(name: String): Pet {
      val response = __client.post("negotiated") {
        `header`(HttpHeaders.Accept, ContentType.Application.Xml)
        setBody(MultiPartFormDataContent(formData {
          append("name", name)
        }))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }
}
