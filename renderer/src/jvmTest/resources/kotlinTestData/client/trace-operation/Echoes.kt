package io.github.nomisrev.render.test.client.trace.operation

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.request
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLParameter
import kotlin.Long
import kotlin.String

public class Echoes internal constructor(
  private val __client: HttpClient,
) {
  public fun id(id: String): IdPath = IdPath(__client, id)

  public class IdPath internal constructor(
    private val __client: HttpClient,
    private val _id: String,
  ) {
    public val trace: Trace = Trace(__client, _id)

    public class Trace internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public suspend operator fun invoke(
        xTraceId: String,
        limit: Long? = null,
        method: String? = null,
      ): Echo {
        val response = __client.request("echoes/${checkedPathSegment(this._id.encodeURLParameter())}") {
          this.method = HttpMethod.Trace
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (limit != null) {
            this.url.encodedParameters.append("limit", limit.toString())
          }
          if (method != null) {
            this.url.encodedParameters.append("method", method.encodeURLParameter())
          }
          `header`("X-Trace-Id", xTraceId)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
