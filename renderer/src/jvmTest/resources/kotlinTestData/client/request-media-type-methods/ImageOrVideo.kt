package io.github.nomisrev.render.test.client.request.media.type.methods

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.ByteArray

public class ImageOrVideo internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun image(body: ByteArray, contentType: ContentType) {
      val response = __client.post("image-or-video") {
        require(contentType.match(ContentType("image", "*")) && contentType.contentSubtype != "*") {
          "contentType must be a media type in image/*, but was $contentType"
        }
        contentType(contentType)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun video(body: ByteArray, contentType: ContentType) {
      val response = __client.post("image-or-video") {
        require(contentType.match(ContentType("video", "*")) && contentType.contentSubtype != "*") {
          "contentType must be a media type in video/*, but was $contentType"
        }
        contentType(contentType)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
