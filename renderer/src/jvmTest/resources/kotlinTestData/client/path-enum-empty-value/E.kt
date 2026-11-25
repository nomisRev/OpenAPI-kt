package io.github.nomisrev.render.test.client.path.`enum`.empty.`value`

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`

public class E internal constructor(
  private val __client: HttpClient,
) {
  public val empty: Empty = Empty(__client)

  public val empty2: Empty2 = Empty2(__client)

  public class Empty internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val response = __client.get("e/empty")
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class Empty2 internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val response = __client.get("e/")
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}
