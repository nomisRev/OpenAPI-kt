package io.github.nomisrev.render.test.client.json.pointer.reference

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable

public class Orders internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public fun id(id: String): IdPath = IdPath(__client, id)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      body: User.Address,
      verbose: Boolean? = null,
      role: User.Role? = null,
    ): Response {
      val response = __client.post("orders") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        if (verbose != null) {
          this.url.encodedParameters.append("verbose", verbose.toString())
        }
        if (role != null) {
          this.url.encodedParameters.append("role", role.value.encodeURLParameter())
        }
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        401 -> response.body<Response.Unauthorized>()
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      public data class Ok(
        public val `value`: User.Address,
      ) : Response

      @Serializable
      public data class Unauthorized(
        public val message: String,
      ) : Response
    }
  }

  public class IdPath internal constructor(
    private val __client: HttpClient,
    private val _id: String,
  ) {
    public val `get`: Get = Get(__client, _id)

    public class Get internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public suspend operator fun invoke(): Order {
        val response = __client.get("orders/${checkedPathSegment(this._id.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
