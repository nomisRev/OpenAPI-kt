package io.github.nomisrev.render.test.client.json.pointer.reference

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.Boolean
import kotlin.Long
import kotlin.String
import kotlinx.serialization.Serializable

public class Users internal constructor(
  private val __client: HttpClient,
) {
  public fun id(id: Long): IdPath = IdPath(__client, id)

  public class IdPath internal constructor(
    private val __client: HttpClient,
    private val _id: Long,
  ) {
    public val `get`: Get = Get(__client, _id)

    public class Get internal constructor(
      private val __client: HttpClient,
      private val _id: Long,
    ) {
      public suspend operator fun invoke(verbose: Boolean? = null): Response {
        val response = __client.get("users/${this._id}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (verbose != null) {
            this.url.encodedParameters.append("verbose", verbose.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          401 -> response.body<Response.Unauthorized>()
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: User,
        ) : Response

        @Serializable
        public data class Unauthorized(
          public val message: String,
        ) : Response
      }
    }
  }
}
