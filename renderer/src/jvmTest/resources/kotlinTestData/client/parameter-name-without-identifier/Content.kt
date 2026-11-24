package io.github.nomisrev.render.test.client.parameter.name.without.identifier

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String

public class Content internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(query0: String) {
      val response = __client.get("content") {
        this.url.encodedParameters.append("...", query0.encodeURLParameter())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
