package io.github.nomisrev.render.test.client.parameter.name.without.identifier

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlin.collections.List

public class Folders internal constructor(
  private val __client: HttpClient,
) {
  public fun path0(path0: String): Path0Path = Path0Path(__client, path0)

  public class Path0Path internal constructor(
    private val __client: HttpClient,
    private val _path0: String,
  ) {
    public val `get`: Get = Get(__client, _path0)

    public class Get internal constructor(
      private val __client: HttpClient,
      private val _path0: String,
    ) {
      public suspend operator fun invoke(query0: String? = null, tags: List<String>? = null) {
        val response = __client.get("folders/${checkedPathSegment(this._path0.encodeURLParameter())}") {
          if (query0 != null) {
            this.url.encodedParameters.append("", query0.encodeURLParameter())
          }
          tags?.forEach { this.url.encodedParameters.append("tags", it.encodeURLParameter()) }
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
