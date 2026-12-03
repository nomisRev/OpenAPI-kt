package io.github.nomisrev.render.test.client.operation.servers

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.client.request.post
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodedPath
import io.ktor.util.AttributeKey
import kotlin.String

public class Files internal constructor(
  private val __client: HttpClient,
) {
  public fun id(id: String): IdPath = IdPath(__client, id)

  public class IdPath internal constructor(
    private val __client: HttpClient,
    private val _id: String,
  ) {
    public val `get`: Get = Get(__client, _id)

    public val post: Post = Post(__client, _id)

    public class Get internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      private fun __operationUrl(path: String): Url {
        val base = __client.attributes.getOrNull(AttributeKey<String>("OpenAPI servers: https://files.example.com/v1 | https://files-backup.example.com")) ?: "https://files.example.com/v1"
        require(base.startsWith("https://", true) || base.startsWith("http://", true)) { "The operation server requires an absolute HTTP(S) URL." }
        val url = URLBuilder(base)
        url.encodedPath = url.encodedPath.removeSuffix("/") + "/" + path
        return url.build()
      }

      public suspend operator fun invoke() {
        val response = __client.get(__operationUrl("files/${checkedPathSegment(this._id.encodeURLParameter())}"))
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      private fun __operationUrl(path: String): Url {
        val base = __client.attributes.getOrNull(AttributeKey<String>("OpenAPI servers: https://uploads.example.com:8443/media/?token=abc")) ?: "https://uploads.example.com:8443/media/?token=abc"
        require(base.startsWith("https://", true) || base.startsWith("http://", true)) { "The operation server requires an absolute HTTP(S) URL." }
        val url = URLBuilder(base)
        url.encodedPath = url.encodedPath.removeSuffix("/") + "/" + path
        return url.build()
      }

      public suspend operator fun invoke() {
        val response = __client.post(__operationUrl("files/${checkedPathSegment(this._id.encodeURLParameter())}"))
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
