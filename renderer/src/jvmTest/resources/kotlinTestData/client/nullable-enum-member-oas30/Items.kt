package io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`

public class Items internal constructor(
  private val __client: HttpClient,
) {
  public val _300: `300` = `300`(__client)

  public val _600: `600` = `600`(__client)

  public class `300` internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val response = __client.get("items/300")
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class `600` internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val response = __client.get("items/600")
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}
