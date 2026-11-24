package io.github.nomisrev.render.test.client.parameter.name.without.identifier

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String

public class Taken internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(query0: String? = null, query1: String? = null) {
      val response = __client.get("taken") {
        if (query0 != null) {
          this.url.encodedParameters.append("query0", query0.encodeURLParameter())
        }
        if (query1 != null) {
          this.url.encodedParameters.append("...", query1.encodeURLParameter())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
