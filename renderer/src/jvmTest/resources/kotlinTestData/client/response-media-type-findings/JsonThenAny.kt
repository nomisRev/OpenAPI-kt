package io.github.nomisrev.render.test.client.response.media.type.findings

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.ByteArray

public class JsonThenAny internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(): Pet {
      val response = __client.get("json-then-any") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun any(): ByteArray {
      val response = __client.get("json-then-any") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType("*", "*"))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }
}
