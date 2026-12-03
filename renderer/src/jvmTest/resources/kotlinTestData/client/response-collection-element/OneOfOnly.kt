package io.github.nomisrev.render.test.client.response.collection.element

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

public class OneOfOnly internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): List<Item> {
      val response = __client.get("oneOfOnly") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    @Serializable(with = Item.Serializer::class)
    public sealed interface Item {
      @Serializable
      public data class A(
        public val a: String,
      ) : Item

      @Serializable
      public data class B(
        public val b: Long,
      ) : Item

      public object Serializer : KSerializer<Item> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.github.nomisrev.render.test.client.response.collection.element.OneOfOnly.Get.Item", PolymorphicKind.SEALED) {
          element("A", A.serializer().descriptor)
          element("B", B.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): Item {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
            "a" in value -> when {
              admitsOneOfOnly_Get_Item_A(value, json, true) -> json.decodeCase("OneOfOnly.Get.Item", "A", A.serializer(), value)
              admitsOneOfOnly_Get_Item_B(value, json, true) -> json.decodeCase("OneOfOnly.Get.Item", "B", B.serializer(), value)
              admitsOneOfOnly_Get_Item_A(value, json, false) -> json.decodeCase("OneOfOnly.Get.Item", "A", A.serializer(), value)
              admitsOneOfOnly_Get_Item_B(value, json, false) -> json.decodeCase("OneOfOnly.Get.Item", "B", B.serializer(), value)
              else -> json.decodeCase("OneOfOnly.Get.Item", "A", A.serializer(), value)
            }
            "b" in value -> when {
              admitsOneOfOnly_Get_Item_B(value, json, true) -> json.decodeCase("OneOfOnly.Get.Item", "B", B.serializer(), value)
              admitsOneOfOnly_Get_Item_A(value, json, true) -> json.decodeCase("OneOfOnly.Get.Item", "A", A.serializer(), value)
              admitsOneOfOnly_Get_Item_B(value, json, false) -> json.decodeCase("OneOfOnly.Get.Item", "B", B.serializer(), value)
              admitsOneOfOnly_Get_Item_A(value, json, false) -> json.decodeCase("OneOfOnly.Get.Item", "A", A.serializer(), value)
              else -> json.decodeCase("OneOfOnly.Get.Item", "B", B.serializer(), value)
            }
            else -> throw UnionSerializationException(value, "expected one of the keys [a, b]")
          }
        }

        override fun serialize(encoder: Encoder, `value`: Item) {
          when(value) {
            is A -> encoder.encodeSerializableValue(A.serializer(), value)
            is B -> encoder.encodeSerializableValue(B.serializer(), value)
          }
        }
      }
    }
  }
}

internal fun admitsOneOfOnly_Get_Item_A(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["a"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "a" }

internal fun admitsOneOfOnly_Get_Item_B(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["b"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "b" }
