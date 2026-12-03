package io.github.nomisrev.render.test.client.mixed.`enum`.component

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.client.request.cookie
import io.ktor.http.encodeURLParameter
import kotlin.String

public class Items internal constructor(
  private val __client: HttpClient,
) {
  public val a: A = A(__client)

  public val _1: `1` = `1`(__client)

  public class A internal constructor(
    private val __client: HttpClient,
  ) {
    public fun ts(ts: String): TsPath = TsPath(__client, ts)

    public class TsPath internal constructor(
      private val __client: HttpClient,
      private val _ts: String,
    ) {
      public val `get`: Get = Get(__client, _ts)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _ts: String,
      ) {
        public suspend operator fun invoke(cLoose: Loose? = null, cTs: String? = null) {
          val response = __client.get("items/a/${checkedPathSegment(this._ts.encodeURLParameter())}") {
            if (cLoose != null) {
              cookie("cLoose", cLoose.value.content)
            }
            if (cTs != null) {
              cookie("cTs", cTs)
            }
          }
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }
  }

  public class `1` internal constructor(
    private val __client: HttpClient,
  ) {
    public fun ts(ts: String): TsPath = TsPath(__client, ts)

    public class TsPath internal constructor(
      private val __client: HttpClient,
      private val _ts: String,
    ) {
      public val `get`: Get = Get(__client, _ts)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _ts: String,
      ) {
        public suspend operator fun invoke(cLoose: Loose? = null, cTs: String? = null) {
          val response = __client.get("items/1/${checkedPathSegment(this._ts.encodeURLParameter())}") {
            if (cLoose != null) {
              cookie("cLoose", cLoose.value.content)
            }
            if (cTs != null) {
              cookie("cTs", cTs)
            }
          }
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
