package io.github.nomisrev.render.test.client.path.`enum`.empty.`value`

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String

public class Order internal constructor(
  private val __client: HttpClient,
) {
  public val empty: Empty = Empty(__client)

  public val b: B = B(__client)

  public class Empty internal constructor(
    private val __client: HttpClient,
  ) {
    public fun search(search: String): SearchPath = SearchPath(__client, search)

    public class SearchPath internal constructor(
      private val __client: HttpClient,
      private val _search: String,
    ) {
      public val `get`: Get = Get(__client, _search)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _search: String,
      ) {
        public suspend operator fun invoke() {
          val response = __client.get("order//${checkedPathSegment(this._search.encodeURLParameter())}")
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }
  }

  public class B internal constructor(
    private val __client: HttpClient,
  ) {
    public fun search(search: String): SearchPath = SearchPath(__client, search)

    public class SearchPath internal constructor(
      private val __client: HttpClient,
      private val _search: String,
    ) {
      public val `get`: Get = Get(__client, _search)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _search: String,
      ) {
        public suspend operator fun invoke() {
          val response = __client.get("order/B/${checkedPathSegment(this._search.encodeURLParameter())}")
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
