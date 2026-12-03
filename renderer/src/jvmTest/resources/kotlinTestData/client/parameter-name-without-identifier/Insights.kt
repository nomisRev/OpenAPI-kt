package io.github.nomisrev.render.test.client.parameter.name.without.identifier

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String

public class Insights internal constructor(
  private val __client: HttpClient,
) {
  public fun insightId(insightId: String): InsightIdPath = InsightIdPath(__client, insightId)

  public class InsightIdPath internal constructor(
    private val __client: HttpClient,
    private val _insightId: String,
  ) {
    public val `get`: Get = Get(__client, _insightId)

    public val query: Query = Query(__client, _insightId)

    public class Get internal constructor(
      private val __client: HttpClient,
      private val _insightId: String,
    ) {
      public suspend operator fun invoke() {
        val response = __client.get("insights/${checkedPathSegment(this._insightId.encodeURLParameter())}")
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }

    public class Query internal constructor(
      private val __client: HttpClient,
      private val _insightId: String,
    ) {
      public val `get`: Get = Get(__client, _insightId)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _insightId: String,
      ) {
        public suspend operator fun invoke() {
          val response = __client.get("insights/${checkedPathSegment(this._insightId.encodeURLParameter())}/query")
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
