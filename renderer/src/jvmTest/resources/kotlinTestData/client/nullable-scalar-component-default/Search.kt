package io.github.nomisrev.render.test.client.nullable.scalar.component.default

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import kotlin.Long

public class Search internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(req: Long?, w: Long? = null) {
      val response = __client.get("search") {
        if (w != null) {
          this.url.encodedParameters.append("w", w.toString())
        }
        if (req != null) {
          this.url.encodedParameters.append("req", req.toString())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
