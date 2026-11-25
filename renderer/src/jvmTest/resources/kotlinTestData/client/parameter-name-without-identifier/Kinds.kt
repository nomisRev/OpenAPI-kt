package io.github.nomisrev.render.test.client.parameter.name.without.identifier

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String

public class Kinds internal constructor(
  private val __client: HttpClient,
) {
  public val a: A = A(__client)

  public val b: B = B(__client)

  public class A internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(query0: String? = null) {
        val response = __client.get("kinds/a") {
          if (query0 != null) {
            this.url.encodedParameters.append("", query0.encodeURLParameter())
          }
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class B internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(query0: String? = null) {
        val response = __client.get("kinds/b") {
          if (query0 != null) {
            this.url.encodedParameters.append("", query0.encodeURLParameter())
          }
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}
