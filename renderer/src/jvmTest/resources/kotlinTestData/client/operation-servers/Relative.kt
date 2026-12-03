package io.github.nomisrev.render.test.client.operation.servers

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.encodedPath
import io.ktor.util.AttributeKey
import kotlin.String

public class Relative internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    private fun __operationUrl(path: String): Url {
      val base = __client.attributes.getOrNull(AttributeKey<String>("OpenAPI servers: ../relative")) ?: error("Supply an absolute URL for the operation server '../relative' in the client constructor.")
      require(base.startsWith("https://", true) || base.startsWith("http://", true)) { "The operation server requires an absolute HTTP(S) URL." }
      val url = URLBuilder(base)
      url.encodedPath = url.encodedPath.removeSuffix("/") + "/" + path
      return url.build()
    }

    public suspend operator fun invoke() {
      val response = __client.get(__operationUrl("relative"))
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
