package io.github.nomisrev.render.test.client.digit.leading.path.segment

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import io.ktor.http.formUrlEncode
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class _20100401 internal constructor(
  private val __client: HttpClient,
) {
  public val apps: Apps = Apps(__client)

  public val accounts: Accounts = Accounts(__client)

  public class Apps internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val response = __client.post("2010-04-01/Apps")
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      public suspend operator fun invoke(method: Body.Method? = null) {
        val response = __client.post("2010-04-01/Apps") {
          contentType(ContentType.Application.FormUrlEncoded)
          setBody(Parameters.build {
            if (method != null) {
              append("Method", method.toString())
            }
          }.formUrlEncode())
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      public object Body {
        @Serializable
        public enum class Method {
          GET,
          POST,
        }
      }
    }
  }

  public class Accounts internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public fun sid(sid: String): SidPath = SidPath(__client, sid)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun json(body: Body) {
        val response = __client.post("2010-04-01/Accounts") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      public suspend fun xml(body: Body) {
        val response = __client.post("2010-04-01/Accounts") {
          contentType(ContentType.Application.Xml)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Body(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val name: String? = null,
      )
    }

    public class SidPath internal constructor(
      private val __client: HttpClient,
      private val _sid: String,
    ) {
      public val calls: Calls = Calls(__client, _sid)

      public class Calls internal constructor(
        private val __client: HttpClient,
        private val _sid: String,
      ) {
        public val post: Post = Post(__client, _sid)

        public class Post internal constructor(
          private val __client: HttpClient,
          private val _sid: String,
        ) {
          public suspend operator fun invoke() {
            val response = __client.post("2010-04-01/Accounts/${checkedPathSegment(this._sid.encodeURLParameter())}/Calls")
            if (response.status.value != 204) throw ResponseException(response, "")
          }

          public suspend operator fun invoke(status: Body.Status? = null) {
            val response = __client.post("2010-04-01/Accounts/${checkedPathSegment(this._sid.encodeURLParameter())}/Calls") {
              contentType(ContentType.Application.FormUrlEncoded)
              setBody(Parameters.build {
                if (status != null) {
                  append("Status", status.value)
                }
              }.formUrlEncode())
            }
            if (response.status.value != 204) throw ResponseException(response, "")
          }

          public object Body {
            @Serializable
            public enum class Status(
              public val `value`: String,
            ) {
              @SerialName("queued")
              Queued("queued"),
              @SerialName("done")
              Done("done"),
              ;
            }
          }
        }
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
