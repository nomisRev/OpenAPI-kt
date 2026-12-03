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

public class SeveralStatuses internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("several-statuses") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> response.body<Response.Ok>()
        201 -> response.body<Response.Created>()
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Ok(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val id: String? = null,
      ) : Response

      @Serializable(with = Created.Serializer::class)
      public sealed interface Created : Response {
        @Serializable
        @JvmInline
        public value class CaseUser(
          public val `value`: User,
        ) : Created

        @Serializable
        @JvmInline
        public value class CaseString(
          public val `value`: String,
        ) : Created

        public object Serializer : KSerializer<Created> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.inline.nullable.body.SeveralStatuses.Get.Response.Created", PolymorphicKind.SEALED) {
            element("CaseUser", User.serializer().descriptor)
            element("CaseString", String.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Created {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("SeveralStatuses.Get.Response.Created", "CaseString", String.serializer(), value))
              value is JsonObject -> CaseUser(json.decodeCase("SeveralStatuses.Get.Response.Created", "CaseUser", User.serializer(), value))
              else -> throw UnionSerializationException(value, "expected a string or an object")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Created) {
            when(value) {
              is CaseUser -> encoder.encodeSerializableValue(User.serializer(), value.value)
              is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
            }
          }
        }
      }
    }
  }
}
