package io.github.nomisrev.render.test.client.wide.operation

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.Any
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.Unit
import kotlin.collections.MutableMap
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

public class Search internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(configure: Request.() -> Unit) {
      val requestOptions = Request().apply(configure)
      val batch = requestOptions.batch
      val addressCity = requestOptions.addressCity
      val limit = requestOptions.limit
      val response = __client.get("search") {
        if (addressCity != null) {
          this.url.encodedParameters.append("address__city", addressCity.encodeURLParameter())
        }
        if (limit != null) {
          this.url.encodedParameters.append("limit", limit.toString())
        }
        `header`("batch", batch.toString())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public class Request {
      private val assignedValues: MutableMap<String, Any?> =
          mutableMapOf<String, Any?>().withDefault { error("Missing required request argument: " + it) }

      public var batch: Long by assignedValues

      public var addressCity: String? = null

      public var limit: Long? = null
    }
  }

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(requestOptions: Request) {
      val token = requestOptions.token
      val response = __client.post("search") {
        this.url.encodedParameters.append("token", token.encodeURLParameter())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend operator fun invoke(requestOptions: Request2) {
      val token = requestOptions.token
      val label = requestOptions.label
      val comment = requestOptions.comment
      val response = __client.post("search") {
        this.url.encodedParameters.append("token", token.encodeURLParameter())
        contentType(ContentType.Application.Json)
        setBody(Body(label = label, comment = comment))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    internal data class Body(
      public val label: String?,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val comment: String? = null,
    )

    public class Request {
      private val assignedValues: MutableMap<String, Any?> =
          mutableMapOf<String, Any?>().withDefault { error("Missing required request argument: " + it) }

      public var token: String by assignedValues
    }

    public class Request2 {
      private val assignedValues: MutableMap<String, Any?> =
          mutableMapOf<String, Any?>().withDefault { error("Missing required request argument: " + it) }

      public var token: String by assignedValues

      public var label: String? by assignedValues

      public var comment: String? = null
    }
  }
}
