package io.github.nomisrev.render.test.client.`inline`.nullable.body

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

public class SeveralMediaTypes internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun json(): JsonResponse? {
      val response = __client.get("several-media-types") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun vndApiJson(): VndApiJsonResponse? {
      val response = __client.get("several-media-types") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType("application", "vnd.api+json"))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class JsonResponse(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val id: String? = null,
    )

    @Serializable(with = VndApiJsonResponse.Serializer::class)
    public sealed interface VndApiJsonResponse {
      @Serializable
      @JvmInline
      public value class CaseUser(
        public val `value`: User,
      ) : VndApiJsonResponse

      @Serializable
      @JvmInline
      public value class CaseString(
        public val `value`: String,
      ) : VndApiJsonResponse

      public object Serializer : KSerializer<VndApiJsonResponse> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.github.nomisrev.render.test.client.inline.nullable.body.SeveralMediaTypes.Get.VndApiJsonResponse", PolymorphicKind.SEALED) {
          element("CaseUser", User.serializer().descriptor)
          element("CaseString", String.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): VndApiJsonResponse {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("SeveralMediaTypes.Get.VndApiJsonResponse", "CaseString", String.serializer(), value))
            value is JsonObject -> CaseUser(json.decodeCase("SeveralMediaTypes.Get.VndApiJsonResponse", "CaseUser", User.serializer(), value))
            else -> throw UnionSerializationException(value, "expected a string or an object")
          }
        }

        override fun serialize(encoder: Encoder, `value`: VndApiJsonResponse) {
          when(value) {
            is CaseUser -> encoder.encodeSerializableValue(User.serializer(), value.value)
            is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          }
        }
      }
    }
  }
}
