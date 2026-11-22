package io.github.nomisrev.render.test.client.trace.operation

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.client.request.request
import io.ktor.http.HttpMethod

public class Anything internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val trace: Trace = Trace(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke() {
      val response = __client.get("anything")
      if (response.status.value != 200) throw ResponseException(response, "")
    }
  }

  public class Trace internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke() {
      val response = __client.request("anything") {
        this.method = HttpMethod.Trace
      }
      if (response.status.value != 200) throw ResponseException(response, "")
    }
  }
}
