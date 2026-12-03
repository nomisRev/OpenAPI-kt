package io.github.nomisrev.render.test.client.binary.json

import io.github.nomisrev.render.test.client.binary.json.multipart.FilePart
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlin.ByteArray
import kotlin.collections.List

public class Forecast internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(body: WindJson): WindJson {
      val response = __client.post("forecast") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun multipart(dir: ByteArray, images: Wind.Images): WindJson {
      val response = __client.post("forecast") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        setBody(MultiPartFormDataContent(formData {
          append("dir", dir)
          when (images) {
            is Wind.Images.CaseBinary -> {
              append("images", images.value)
            }
            is Wind.Images.CaseBinaries -> {
              images.value.forEach {
                append("images", it)
              }
            }
          }
        }))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun multipartFiles(dir: FilePart, images: List<FilePart>): WindJson {
      val response = __client.post("forecast") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        setBody(MultiPartFormDataContent(formData {
          dir.appendTo(this, "dir")
          images.forEach { it.appendTo(this, "images") }
        }))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }
}
