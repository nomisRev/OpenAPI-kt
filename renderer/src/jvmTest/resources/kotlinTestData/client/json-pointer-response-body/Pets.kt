package io.github.nomisrev.render.test.client.json.pointer.response.body

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.String
import kotlinx.serialization.Serializable

public class Pets internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(): Response {
      val response = __client.get("pets") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun vndApiJson(): Response {
      val response = __client.get("pets") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType("application", "vnd.api+json"))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    @Serializable
    public data class Response(
      public val title: String,
    )
  }
}
