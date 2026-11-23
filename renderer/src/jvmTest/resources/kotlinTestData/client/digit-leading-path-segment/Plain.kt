package io.github.nomisrev.render.test.client.digit.leading.path.segment

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Plain internal constructor(
  private val __client: HttpClient,
) {
  public val _2: `2` = `2`(__client)

  public val accounts: Accounts = Accounts(__client)

  public class `2` internal constructor(
    private val __client: HttpClient,
  ) {
    public val items: Items = Items(__client)

    public class Items internal constructor(
      private val __client: HttpClient,
    ) {
      public val post: Post = Post(__client)

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke() {
          val response = __client.post("plain/2/Items")
          if (response.status.value != 204) throw ResponseException(response, "")
        }

        public suspend operator fun invoke(kind: Body.Kind? = null) {
          val response = __client.post("plain/2/Items") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(Parameters.build {
              if (kind != null) {
                append("Kind", kind.value)
              }
            }.formUrlEncode())
          }
          if (response.status.value != 204) throw ResponseException(response, "")
        }

        public object Body {
          @Serializable
          public enum class Kind(
            public val `value`: String,
          ) {
            @SerialName("a")
            A("a"),
            @SerialName("b")
            B("b"),
            ;
          }
        }
      }
    }
  }

  public class Accounts internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val response = __client.post("plain/Accounts")
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      public suspend operator fun invoke(method: Body.Method? = null) {
        val response = __client.post("plain/Accounts") {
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
}
