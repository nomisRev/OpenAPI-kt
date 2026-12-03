package io.github.nomisrev.render.test.client.json.pointer.parameter

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import io.ktor.http.formUrlEncode
import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

public class Owned internal constructor(
  private val __client: HttpClient,
) {
  public val search: Search = Search(__client)

  public val `by`: By = By(__client)

  public val items: Items = Items(__client)

  public val form: Form = Form(__client)

  public val pick: Pick = Pick(__client)

  public class Search internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        status: Volumes.Get.Response.Status? = null,
        range: Volumes.Get.Response.Range? = null,
        window: Volumes.Get.Response.Range? = null,
        kinds: List<Volumes.Get.Response.Kinds>? = null,
        xStatus: Volumes.Get.Response.Status? = null,
        xRange: Volumes.Get.Response.Range? = null,
        xKinds: List<Volumes.Get.Response.Kinds>? = null,
      ) {
        val response = __client.get("owned/search") {
          if (status != null) {
            this.url.encodedParameters.append("status", status.value.encodeURLParameter())
          }
          if (range != null) {
            this.url.encodedParameters.append("range%5Bfrom%5D", range.from.toString())
            if (range.to != null) {
              this.url.encodedParameters.append("range%5Bto%5D", range.to.toString())
            }
          }
          if (window != null) {
            this.url.encodedParameters.append("from", window.from.toString())
            if (window.to != null) {
              this.url.encodedParameters.append("to", window.to.toString())
            }
          }
          kinds?.forEach { this.url.encodedParameters.append("kinds", it.value.encodeURLParameter()) }
          if (xStatus != null) {
            `header`("X-Status", xStatus.value)
          }
          if (xRange != null) {
            `header`("X-Range", listOfNotNull("from,${xRange.from}", xRange.to?.let { "to,$it" }).joinToString(","))
          }
          if (!xKinds.isNullOrEmpty()) {
            `header`("X-Kinds", xKinds.joinToString(",") { it.value })
          }
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class By internal constructor(
    private val __client: HttpClient,
  ) {
    public val active: Active = Active(__client)

    public val archived: Archived = Archived(__client)

    public class Active internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke() {
          val response = __client.get("owned/by/active")
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }

    public class Archived internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke() {
          val response = __client.get("owned/by/archived")
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }
  }

  public class Items internal constructor(
    private val __client: HttpClient,
  ) {
    public fun kinds(kinds: List<Volumes.Get.Response.Kinds>): KindsPath = KindsPath(__client, kinds)

    public class KindsPath internal constructor(
      private val __client: HttpClient,
      private val _kinds: List<Volumes.Get.Response.Kinds>,
    ) {
      public val `get`: Get = Get(__client, _kinds)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _kinds: List<Volumes.Get.Response.Kinds>,
      ) {
        public suspend operator fun invoke() {
          val response = __client.get("owned/items/${this._kinds.joinToString(",") { it.value.encodeURLParameter() }}")
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }
  }

  public class Form internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        status: Volumes.Get.Response.Status? = null,
        range: Volumes.Get.Response.Range? = null,
        window: Volumes.Get.Response.Range? = null,
        kinds: List<Volumes.Get.Response.Kinds>? = null,
      ) {
        val response = __client.post("owned/form") {
          contentType(ContentType.Application.FormUrlEncoded)
          setBody(Parameters.build {
            if (status != null) {
              append("status", status.value)
            }
            if (range != null) {
              append("range[from]", range.from.toString())
              if (range.to != null) {
                append("range[to]", range.to.toString())
              }
            }
            if (window != null) {
              append("from", window.from.toString())
              if (window.to != null) {
                append("to", window.to.toString())
              }
            }
            if (kinds != null) {
              appendAll("kinds", kinds.map { it.value })
            }
          }.formUrlEncode())
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class Pick internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("owned/pick") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CaseStatus(
          public val `value`: Volumes.Get.Response.Status,
        ) : Response

        @Serializable
        @JvmInline
        public value class CaseRange(
          public val `value`: Volumes.Get.Response.Range,
        ) : Response

        @Serializable
        public data class CaseElse(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.parameter.Owned.Pick.Get.Response", PolymorphicKind.SEALED) {
            element("CaseStatus", Volumes.Get.Response.Status.serializer().descriptor)
            element("CaseRange", Volumes.Get.Response.Range.serializer().descriptor)
            element("CaseElse", CaseElse.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> CaseStatus(json.decodeCase("Owned.Pick.Get.Response", "CaseStatus", Volumes.Get.Response.Status.serializer(), value))
              value is JsonObject -> when {
                "from" in value -> when {
                  admitsVolumes_Get_Response_Range(value, json, true) -> CaseRange(json.decodeCase("Owned.Pick.Get.Response", "CaseRange", Volumes.Get.Response.Range.serializer(), value))
                  admitsOwned_Pick_Get_Response_CaseElse(value, json, true) -> json.decodeCase("Owned.Pick.Get.Response", "CaseElse", CaseElse.serializer(), value)
                  admitsVolumes_Get_Response_Range(value, json, false) -> CaseRange(json.decodeCase("Owned.Pick.Get.Response", "CaseRange", Volumes.Get.Response.Range.serializer(), value))
                  admitsOwned_Pick_Get_Response_CaseElse(value, json, false) -> json.decodeCase("Owned.Pick.Get.Response", "CaseElse", CaseElse.serializer(), value)
                  else -> CaseRange(json.decodeCase("Owned.Pick.Get.Response", "CaseRange", Volumes.Get.Response.Range.serializer(), value))
                }
                "other" in value -> when {
                  admitsOwned_Pick_Get_Response_CaseElse(value, json, true) -> json.decodeCase("Owned.Pick.Get.Response", "CaseElse", CaseElse.serializer(), value)
                  admitsVolumes_Get_Response_Range(value, json, true) -> CaseRange(json.decodeCase("Owned.Pick.Get.Response", "CaseRange", Volumes.Get.Response.Range.serializer(), value))
                  admitsOwned_Pick_Get_Response_CaseElse(value, json, false) -> json.decodeCase("Owned.Pick.Get.Response", "CaseElse", CaseElse.serializer(), value)
                  admitsVolumes_Get_Response_Range(value, json, false) -> CaseRange(json.decodeCase("Owned.Pick.Get.Response", "CaseRange", Volumes.Get.Response.Range.serializer(), value))
                  else -> json.decodeCase("Owned.Pick.Get.Response", "CaseElse", CaseElse.serializer(), value)
                }
                else -> throw UnionSerializationException(value, "expected one of the keys [from, other]")
              }
              else -> throw UnionSerializationException(value, "expected a string or an object")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseStatus -> encoder.encodeSerializableValue(Volumes.Get.Response.Status.serializer(), value.value)
              is CaseRange -> encoder.encodeSerializableValue(Volumes.Get.Response.Range.serializer(), value.value)
              is CaseElse -> encoder.encodeSerializableValue(CaseElse.serializer(), value)
            }
          }
        }
      }
    }
  }
}

internal fun admitsOwned_Pick_Get_Response_CaseElse(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }
