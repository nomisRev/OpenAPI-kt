package io.github.nomisrev.render.test.client.response.collection.element

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.OptIn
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
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class RefUnion internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): List<Item> {
      val response = __client.get("refUnion") {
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
      public value class CaseA(
        public val `value`: A,
      ) : Item

      @Serializable
      @JvmInline
      public value class CaseB(
        public val `value`: B,
      ) : Item

      public object Serializer : KSerializer<Item> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.github.nomisrev.render.test.client.response.collection.element.RefUnion.Get.Item", PolymorphicKind.SEALED) {
          element("CaseA", A.serializer().descriptor)
          element("CaseB", B.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): Item {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
            "a" in value -> when {
              admitsA(value, json, true) -> CaseA(json.decodeCase("RefUnion.Get.Item", "CaseA", A.serializer(), value))
              admitsB(value, json, true) -> CaseB(json.decodeCase("RefUnion.Get.Item", "CaseB", B.serializer(), value))
              admitsA(value, json, false) -> CaseA(json.decodeCase("RefUnion.Get.Item", "CaseA", A.serializer(), value))
              admitsB(value, json, false) -> CaseB(json.decodeCase("RefUnion.Get.Item", "CaseB", B.serializer(), value))
              else -> CaseA(json.decodeCase("RefUnion.Get.Item", "CaseA", A.serializer(), value))
            }
            "b" in value -> when {
              admitsB(value, json, true) -> CaseB(json.decodeCase("RefUnion.Get.Item", "CaseB", B.serializer(), value))
              admitsA(value, json, true) -> CaseA(json.decodeCase("RefUnion.Get.Item", "CaseA", A.serializer(), value))
              admitsB(value, json, false) -> CaseB(json.decodeCase("RefUnion.Get.Item", "CaseB", B.serializer(), value))
              admitsA(value, json, false) -> CaseA(json.decodeCase("RefUnion.Get.Item", "CaseA", A.serializer(), value))
              else -> CaseB(json.decodeCase("RefUnion.Get.Item", "CaseB", B.serializer(), value))
            }
            else -> throw UnionSerializationException(value, "expected one of the keys [a, b]")
          }
        }

        override fun serialize(encoder: Encoder, `value`: Item) {
          when(value) {
            is CaseA -> encoder.encodeSerializableValue(A.serializer(), value.value)
            is CaseB -> encoder.encodeSerializableValue(B.serializer(), value.value)
          }
        }
      }
    }
  }
}
