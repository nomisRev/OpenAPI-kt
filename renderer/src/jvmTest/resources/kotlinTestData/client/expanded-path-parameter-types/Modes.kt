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

public class Modes internal constructor(
  private val __client: HttpClient,
) {
  public val mode: Mode = Mode(__client)

  public val other: Other = Other(__client)

  public class Mode internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(level: Mode2.Post.Body.Level? = null) {
        val response = __client.post("modes/mode") {
          contentType(ContentType.Application.FormUrlEncoded)
          setBody(Parameters.build {
            if (level != null) {
              append("level", level.value)
            }
          }.formUrlEncode())
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class Other internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(level: Mode2.Post.Body.Level? = null) {
        val response = __client.post("modes/other") {
          contentType(ContentType.Application.FormUrlEncoded)
          setBody(Parameters.build {
            if (level != null) {
              append("level", level.value)
            }
          }.formUrlEncode())
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public object Mode2 {
    public object Post {
      public object Body {
        @Serializable
        public enum class Level(
          public val `value`: String,
        ) {
          @SerialName("low")
          Low("low"),
          @SerialName("high")
          High("high"),
          ;
        }
      }
    }
  }
}
