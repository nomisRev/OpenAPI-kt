package io.github.nomisrev.render.test.client.media.type.body.names

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class OneOfOrMultipart internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(body: A) {
      val response = __client.post("one-of-or-multipart") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun json(body: B) {
      val response = __client.post("one-of-or-multipart") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun multipart(kind: Body.Kind? = null, meta: Body.Meta? = null) {
      val response = __client.post("one-of-or-multipart") {
        setBody(MultiPartFormDataContent(formData {
          if (kind != null) {
            append("kind", kind.value)
          }
          if (meta != null) {
            append("meta", Json.encodeToString(meta))
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    public data class A(
      public val a: String,
    )

    @Serializable
    public data class B(
      public val b: Long,
    )

    public object Body {
      @Serializable
      public enum class Kind(
        public val `value`: String,
      ) {
        @SerialName("invoice")
        Invoice("invoice"),
        @SerialName("receipt")
        Receipt("receipt"),
        ;
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Meta(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val note: String? = null,
      )
    }
  }
}

internal fun admitsOneOfOrMultipart_Post_A(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["a"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "a" }

internal fun admitsOneOfOrMultipart_Post_B(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["b"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "b" }
