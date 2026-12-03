package io.github.api

import io.github.model.BasicError
import io.github.model.Thread
import io.github.model.ThreadSubscription
import io.github.model.ValidationError
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.delete
import io.ktor.client.request.patch
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.time.Instant
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Notifications internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val put: Put = Put(__client)

  public val threads: Threads = Threads(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      all: Boolean? = null,
      participating: Boolean? = null,
      since: Instant? = null,
      before: Instant? = null,
      page: Long? = null,
      perPage: Long? = null,
    ): Response {
      val response = __client.get("notifications") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        if (all != null) {
          this.url.encodedParameters.append("all", all.toString())
        }
        if (participating != null) {
          this.url.encodedParameters.append("participating", participating.toString())
        }
        if (since != null) {
          this.url.encodedParameters.append("since", since.toString().encodeURLParameter())
        }
        if (before != null) {
          this.url.encodedParameters.append("before", before.toString().encodeURLParameter())
        }
        if (page != null) {
          this.url.encodedParameters.append("page", page.toString())
        }
        if (perPage != null) {
          this.url.encodedParameters.append("per_page", perPage.toString())
        }
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        304 -> Response.NotModified
        401 -> Response.Unauthorized(response.body())
        403 -> Response.Forbidden(response.body())
        422 -> Response.UnprocessableEntity(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      public data class Ok(
        public val `value`: List<Thread>,
      ) : Response

      public data object NotModified : Response

      public data class Unauthorized(
        public val `value`: BasicError,
      ) : Response

      public data class Forbidden(
        public val `value`: BasicError,
      ) : Response

      public data class UnprocessableEntity(
        public val `value`: ValidationError,
      ) : Response
    }
  }

  public class Put internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.put("notifications") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        202 -> response.body<Response.Accepted>()
        205 -> Response.ResetContent
        304 -> Response.NotModified
        401 -> Response.Unauthorized(response.body())
        403 -> Response.Forbidden(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    public suspend operator fun invoke(lastReadAt: Instant? = null, read: Boolean? = null): Response {
      val response = __client.put("notifications") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        contentType(ContentType.Application.Json)
        setBody(Body(lastReadAt = lastReadAt, read = read))
      }
      return when (response.status.value) {
        202 -> response.body<Response.Accepted>()
        205 -> Response.ResetContent
        304 -> Response.NotModified
        401 -> Response.Unauthorized(response.body())
        403 -> Response.Forbidden(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    internal data class Body(
      @SerialName("last_read_at")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val lastReadAt: Instant? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val read: Boolean? = null,
    )

    public sealed interface Response {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Accepted(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val message: String? = null,
      ) : Response

      public data object ResetContent : Response

      public data object NotModified : Response

      public data class Unauthorized(
        public val `value`: BasicError,
      ) : Response

      public data class Forbidden(
        public val `value`: BasicError,
      ) : Response
    }
  }

  public class Threads internal constructor(
    private val __client: HttpClient,
  ) {
    public fun threadId(threadId: Long): ThreadIdPath = ThreadIdPath(__client, threadId)

    public class ThreadIdPath internal constructor(
      private val __client: HttpClient,
      private val _threadId: Long,
    ) {
      public val delete: Delete = Delete(__client, _threadId)

      public val `get`: Get = Get(__client, _threadId)

      public val patch: Patch = Patch(__client, _threadId)

      public val subscription: Subscription = Subscription(__client, _threadId)

      public class Delete internal constructor(
        private val __client: HttpClient,
        private val _threadId: Long,
      ) {
        public suspend operator fun invoke() {
          val response = __client.delete("notifications/threads/${this._threadId}")
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _threadId: Long,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.get("notifications/threads/${this._threadId}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            200 -> Response.Ok(response.body())
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data class Ok(
            public val `value`: Thread,
          ) : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Patch internal constructor(
        private val __client: HttpClient,
        private val _threadId: Long,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.patch("notifications/threads/${this._threadId}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            205 -> Response.ResetContent
            304 -> Response.NotModified
            403 -> Response.Forbidden(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data object ResetContent : Response

          public data object NotModified : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Subscription internal constructor(
        private val __client: HttpClient,
        private val _threadId: Long,
      ) {
        public val delete: Delete = Delete(__client, _threadId)

        public val `get`: Get = Get(__client, _threadId)

        public val put: Put = Put(__client, _threadId)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _threadId: Long,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.delete("notifications/threads/${this._threadId}/subscription") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              204 -> Response.NoContent
              304 -> Response.NotModified
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            public data object NoContent : Response

            public data object NotModified : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _threadId: Long,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.get("notifications/threads/${this._threadId}/subscription") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              200 -> Response.Ok(response.body())
              304 -> Response.NotModified
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            public data class Ok(
              public val `value`: ThreadSubscription,
            ) : Response

            public data object NotModified : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response
          }
        }

        public class Put internal constructor(
          private val __client: HttpClient,
          private val _threadId: Long,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.put("notifications/threads/${this._threadId}/subscription") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              200 -> Response.Ok(response.body())
              304 -> Response.NotModified
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public suspend operator fun invoke(ignored: Boolean? = null): Response {
            val response = __client.put("notifications/threads/${this._threadId}/subscription") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              contentType(ContentType.Application.Json)
              setBody(Body(ignored = ignored))
            }
            return when (response.status.value) {
              200 -> Response.Ok(response.body())
              304 -> Response.NotModified
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          internal data class Body(
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val ignored: Boolean? = null,
          )

          public sealed interface Response {
            public data class Ok(
              public val `value`: ThreadSubscription,
            ) : Response

            public data object NotModified : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response
          }
        }
      }
    }
  }
}
