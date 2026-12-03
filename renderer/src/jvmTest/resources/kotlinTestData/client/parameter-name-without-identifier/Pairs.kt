package io.github.nomisrev.render.test.client.parameter.name.without.identifier

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String

public class Pairs internal constructor(
  private val __client: HttpClient,
) {
  public fun path0(path0: String): Path0Path = Path0Path(__client, path0)

  public class Path0Path internal constructor(
    private val __client: HttpClient,
    private val _path0: String,
  ) {
    public fun path1(path1: String): Path1Path = Path1Path(__client, _path0, path1)

    public class Path1Path internal constructor(
      private val __client: HttpClient,
      private val _path0: String,
      private val _path1: String,
    ) {
      public val `get`: Get = Get(__client, _path0, _path1)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _path0: String,
        private val _path1: String,
      ) {
        public suspend operator fun invoke() {
          val response = __client.get("pairs/${checkedPathSegment(this._path0.encodeURLParameter())}/${checkedPathSegment(this._path1.encodeURLParameter())}")
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
