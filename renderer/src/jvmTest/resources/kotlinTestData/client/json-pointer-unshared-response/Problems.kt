package io.github.nomisrev.render.test.client.json.pointer.unshared.response

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import kotlin.String
import kotlinx.serialization.Serializable

public class Problems internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("problems")
      return when (response.status.value) {
        204 -> Response.NoContent
        404 -> Response.NotFound(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      public data object NoContent : Response

      @Serializable
      public data class NotFoundBody(
        public val message: String,
      )

      public data class NotFound(
        public val `value`: NotFoundBody,
      ) : Response
    }
  }
}
