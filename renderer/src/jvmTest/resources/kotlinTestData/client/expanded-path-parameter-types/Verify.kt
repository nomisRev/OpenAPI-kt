package io.github.nomisrev.render.test.client.expanded.path.parameter.types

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

public class Verify internal constructor(
  private val __client: HttpClient,
) {
  public val json: Json = Json(__client)

  public val xml: Xml = Xml(__client)

  public class Json internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(type: Format.Post.Body.Type? = null) {
        val response = __client.post("verify/json") {
          contentType(ContentType.Application.FormUrlEncoded)
          setBody(Parameters.build {
            if (type != null) {
              append("type", type.value)
            }
          }.formUrlEncode())
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class Xml internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(type: Format.Post.Body.Type? = null) {
        val response = __client.post("verify/xml") {
          contentType(ContentType.Application.FormUrlEncoded)
          setBody(Parameters.build {
            if (type != null) {
              append("type", type.value)
            }
          }.formUrlEncode())
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public object Format {
    public object Post {
      public object Body {
        @Serializable
        public enum class Type(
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
