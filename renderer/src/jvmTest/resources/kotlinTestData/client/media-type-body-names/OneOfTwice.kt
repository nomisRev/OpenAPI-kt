package io.github.nomisrev.render.test.client.media.type.body.names

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.Boolean
import kotlin.Long
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class OneOfTwice internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(body: JsonA) {
      val response = __client.post("one-of-twice") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun json(body: B) {
      val response = __client.post("one-of-twice") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun xml(body: XmlA) {
      val response = __client.post("one-of-twice") {
        contentType(ContentType.Application.Xml)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun xml(body: B) {
      val response = __client.post("one-of-twice") {
        contentType(ContentType.Application.Xml)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun xml(body: C) {
      val response = __client.post("one-of-twice") {
        contentType(ContentType.Application.Xml)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    public data class JsonA(
      public val a: String,
    )

    @Serializable
    public data class B(
      public val b: Long,
    )

    @Serializable
    public data class XmlA(
      public val a: Long,
    )

    @Serializable
    public data class C(
      public val c: String,
    )
  }
}

internal fun admitsOneOfTwice_Post_JsonA(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["a"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "a" }

internal fun admitsOneOfTwice_Post_B(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["b"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "b" }

internal fun admitsOneOfTwice_Post_XmlA(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["a"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "a" }

internal fun admitsOneOfTwice_Post_C(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["c"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "c" }
