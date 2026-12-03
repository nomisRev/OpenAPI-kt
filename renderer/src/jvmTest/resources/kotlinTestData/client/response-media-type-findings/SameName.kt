package io.github.nomisrev.render.test.client.response.media.type.findings

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.Long
import kotlin.String

public class SameName internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun textPlain(): String {
      val response = __client.get("same-name") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Text.Plain)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun textPlain2(): Long {
      val response = __client.get("same-name") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType("application", "text-plain"))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }
}
