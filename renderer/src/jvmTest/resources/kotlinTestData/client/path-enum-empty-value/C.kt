package io.github.nomisrev.render.test.client.path.`enum`.empty.`value`

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`

public class C internal constructor(
  private val __client: HttpClient,
) {
  public val empty: Empty = Empty(__client)

  public val b: B = B(__client)

  public val p: P = P(__client)

  public class Empty internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val response = __client.get("c/")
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
      public suspend operator fun invoke() {
        val response = __client.get("c/B")
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class P internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val response = __client.get("c/P")
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}
