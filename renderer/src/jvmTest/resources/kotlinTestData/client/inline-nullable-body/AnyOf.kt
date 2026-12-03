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
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class AnyOf internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response? {
      val response = __client.get("any-of") {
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
      public value class CaseUser(
        public val `value`: User,
      ) : Response

      @Serializable
      @JvmInline
      public value class CaseJsonObject(
        public val `value`: JsonObject,
      ) : Response

      public object Serializer : KSerializer<Response> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.github.nomisrev.render.test.client.inline.nullable.body.AnyOf.Get.Response", PolymorphicKind.SEALED) {
          element("CaseUser", User.serializer().descriptor)
          element("CaseJsonObject", JsonObject.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): Response {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
            else -> when {
              admitsUser(value, json, false) -> CaseUser(json.decodeCase("AnyOf.Get.Response", "CaseUser", User.serializer(), value))
              else -> CaseJsonObject(json.decodeCase("AnyOf.Get.Response", "CaseJsonObject", JsonObject.serializer(), value))
            }
          }
        }

        override fun serialize(encoder: Encoder, `value`: Response) {
          when(value) {
            is CaseUser -> encoder.encodeSerializableValue(User.serializer(), value.value)
            is CaseJsonObject -> encoder.encodeSerializableValue(JsonObject.serializer(), value.value)
          }
        }
      }
    }
  }
}
