package io.github.nomisrev.render.test.client.trailing.slash.path.owner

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

public class Creditors internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke() {
      val response = __client.post("creditors/")
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend operator fun invoke(kind: Body.Kind? = null) {
      val response = __client.post("creditors/") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          if (kind != null) {
            append("kind", kind.value)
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
