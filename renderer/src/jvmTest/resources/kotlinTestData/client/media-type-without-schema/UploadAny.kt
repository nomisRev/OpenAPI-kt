package io.github.nomisrev.render.test.client.media.type.without.schema

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.post
import io.ktor.client.utils.EmptyContent
import io.ktor.http.ContentType
import io.ktor.http.content.OutgoingContent
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlin.Unit

public class UploadAny internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(block: String? = null) {
      val response = __client.post("upload-any") {
        if (block != null) {
          this.url.encodedParameters.append("block", block.encodeURLParameter())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun pdf(block: String? = null, requestBlock: HttpRequestBuilder.() -> Unit = {}) {
      val response = __client.post("upload-any") {
        if (block != null) {
          this.url.encodedParameters.append("block", block.encodeURLParameter())
        }
        requestBlock()
        if (this.body !is EmptyContent && this.contentType() == null && (this.body as? OutgoingContent)?.contentType == null) {
          this.contentType(ContentType.Application.Pdf)
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun imagePng(block: String? = null, requestBlock: HttpRequestBuilder.() -> Unit = {}) {
      val response = __client.post("upload-any") {
        if (block != null) {
          this.url.encodedParameters.append("block", block.encodeURLParameter())
        }
        requestBlock()
        if (this.body !is EmptyContent && this.contentType() == null && (this.body as? OutgoingContent)?.contentType == null) {
          this.contentType(ContentType.Image.PNG)
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
