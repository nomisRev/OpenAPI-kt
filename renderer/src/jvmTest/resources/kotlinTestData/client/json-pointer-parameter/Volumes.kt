package io.github.nomisrev.render.test.client.json.pointer.parameter

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class Volumes internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("volumes") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Response(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val status: Status? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val range: Range? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val kinds: List<Kinds>? = null,
    ) {
      @Serializable
      public enum class Kinds(
        public val `value`: String,
      ) {
        @SerialName("a")
        A("a"),
        @SerialName("b")
        B("b"),
        ;
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Range(
        public val from: Long,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val to: Long? = null,
      )

      @Serializable
      public enum class Status(
        public val `value`: String,
      ) {
        @SerialName("active")
        Active("active"),
        @SerialName("archived")
        Archived("archived"),
        ;
      }
    }
  }
}

internal fun admitsVolumes_Get_Response_Range(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["from"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["to"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "from", "to" -> true; else -> false } }

internal fun admitsVolumes_Get_Response_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Volumes.Get.Response.Status.serializer().descriptor)
