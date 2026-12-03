package io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String

public class Labels internal constructor(
  private val __client: HttpClient,
) {
  public fun label(label: String): LabelPath = LabelPath(__client, label)

  public class LabelPath internal constructor(
    private val __client: HttpClient,
    private val _label: String,
  ) {
    public val codes: Codes = Codes(__client, _label)

    public class Codes internal constructor(
      private val __client: HttpClient,
      private val _label: String,
    ) {
      public val _1: `1` = `1`(__client, _label)

      public val _2: `2` = `2`(__client, _label)

      public class `1` internal constructor(
        private val __client: HttpClient,
        private val _label: String,
      ) {
        public val `get`: Get = Get(__client, _label)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _label: String,
        ) {
          public suspend operator fun invoke() {
            val response = __client.get("labels/${checkedPathSegment(this._label.encodeURLParameter())}/codes/1")
            if (response.status.value != 204) throw ResponseException(response, "")
          }
        }
      }

      public class `2` internal constructor(
        private val __client: HttpClient,
        private val _label: String,
      ) {
        public val `get`: Get = Get(__client, _label)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _label: String,
        ) {
          public suspend operator fun invoke() {
            val response = __client.get("labels/${checkedPathSegment(this._label.encodeURLParameter())}/codes/2")
            if (response.status.value != 204) throw ResponseException(response, "")
          }
        }
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
