package io.github.nomisrev.render.test.client.media.type.body.names

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Token internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(body: JsonBody) {
      val response = __client.post("token") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun form(
      expires: FormBody.Expires? = null,
      realm: Body.Realm? = null,
      scope: FormBody.Scope? = null,
    ) {
      val response = __client.post("token") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          if (expires != null) {
            append("expires", expires.value)
          }
          if (realm != null) {
            append("realm", realm.value)
          }
          if (scope != null) {
            append("scope", scope.value)
          }
        }.formUrlEncode())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class JsonBody(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val expires: Boolean? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val realm: Body.Realm? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val scope: Scope? = null,
    ) {
      @Serializable
      public enum class Scope(
        public val `value`: String,
      ) {
        @SerialName("user")
        User("user"),
        @SerialName("licenses")
        Licenses("licenses"),
        ;
      }
    }

    public object Body {
      @Serializable
      public enum class Realm(
        public val `value`: String,
      ) {
        @SerialName("customer")
        Customer("customer"),
        @SerialName("contributor")
        Contributor("contributor"),
        ;
      }
    }

    public object FormBody {
      @Serializable
      public enum class Expires(
        public val `value`: String,
      ) {
        @SerialName("true")
        True("true"),
        @SerialName("false")
        False("false"),
        ;
      }

      @Serializable
      public enum class Scope(
        public val `value`: String,
      ) {
        @SerialName("user")
        User("user"),
        @SerialName("purchases")
        Purchases("purchases"),
        ;
      }
    }
  }
}
