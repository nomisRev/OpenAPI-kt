package io.github.nomisrev.render.test.client.json.pointer.response.body

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import kotlin.String
import kotlinx.serialization.Serializable

public class Teams internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("teams")
      return when (response.status.value) {
        200 -> response.body<Response.Ok>()
        404 -> response.body<Response.NotFound>()
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      @Serializable
      public data class Ok(
        public val name: String,
      ) : Response

      @Serializable
      public data class NotFound(
        public val message: String,
      ) : Response
    }
  }
}
