package io.github.nomisrev.render.test.client.media.type.body.names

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

public class Shutterstock internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(body: AccessToken) {
      val response = __client.post("shutterstock") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun form(grantType: Body.GrantType? = null) {
      val response = __client.post("shutterstock") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          if (grantType != null) {
            append("grant_type", grantType.value)
          }
        }.formUrlEncode())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public object Body {
      @Serializable
      public enum class GrantType(
        public val `value`: String,
      ) {
        @SerialName("authorization_code")
        AuthorizationCode("authorization_code"),
        @SerialName("refresh_token")
        RefreshToken("refresh_token"),
        ;
      }
    }
  }
}
