package io.github.nomisrev.render.test.client.response.collection.element

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.Double
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

public class NestedUnion internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): List<List<Item>> {
      val response = __client.get("nestedUnion") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    @Serializable(with = Item.Serializer::class)
    public sealed interface Item {
      @Serializable
      @JvmInline
      public value class CaseDouble(
        public val `value`: Double,
      ) : Item

      @Serializable
      @JvmInline
      public value class CaseString(
        public val `value`: String,
      ) : Item

      public object Serializer : KSerializer<Item> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.github.nomisrev.render.test.client.response.collection.element.NestedUnion.Get.Item", PolymorphicKind.SEALED) {
          element("CaseDouble", Double.serializer().descriptor)
          element("CaseString", String.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): Item {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("NestedUnion.Get.Item", "CaseString", String.serializer(), value))
            value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseDouble(json.decodeCase("NestedUnion.Get.Item", "CaseDouble", Double.serializer(), value))
            else -> throw UnionSerializationException(value, "expected a string or a number")
          }
        }

        override fun serialize(encoder: Encoder, `value`: Item) {
          when(value) {
            is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
            is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          }
        }
      }
    }
  }
}
