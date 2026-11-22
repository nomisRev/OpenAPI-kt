package io.github.nomisrev.render.test.client.union.decision.ambiguous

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

@Serializable(with = DetailedOrPlain.Serializer::class)
public sealed interface DetailedOrPlain {
  @Serializable
  @JvmInline
  public value class CaseDetailed(
    public val `value`: Detailed,
  ) : DetailedOrPlain

  @Serializable
  @JvmInline
  public value class CasePlain(
    public val `value`: Plain,
  ) : DetailedOrPlain

  public object Serializer : KSerializer<DetailedOrPlain> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.ambiguous.DetailedOrPlain", PolymorphicKind.SEALED) {
      element("CaseDetailed", Detailed.serializer().descriptor)
      element("CasePlain", Plain.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): DetailedOrPlain {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "detail" in value -> when {
          admitsDetailed(value, json, true) -> CaseDetailed(json.decodeCase("DetailedOrPlain", "CaseDetailed", Detailed.serializer(), value))
          admitsPlain(value, json, true) -> CasePlain(json.decodeCase("DetailedOrPlain", "CasePlain", Plain.serializer(), value))
          admitsDetailed(value, json, false) -> CaseDetailed(json.decodeCase("DetailedOrPlain", "CaseDetailed", Detailed.serializer(), value))
          admitsPlain(value, json, false) -> CasePlain(json.decodeCase("DetailedOrPlain", "CasePlain", Plain.serializer(), value))
          else -> CaseDetailed(json.decodeCase("DetailedOrPlain", "CaseDetailed", Detailed.serializer(), value))
        }
        else -> when {
          admitsPlain(value, json, true) -> CasePlain(json.decodeCase("DetailedOrPlain", "CasePlain", Plain.serializer(), value))
          admitsDetailed(value, json, true) -> CaseDetailed(json.decodeCase("DetailedOrPlain", "CaseDetailed", Detailed.serializer(), value))
          admitsPlain(value, json, false) -> CasePlain(json.decodeCase("DetailedOrPlain", "CasePlain", Plain.serializer(), value))
          admitsDetailed(value, json, false) -> CaseDetailed(json.decodeCase("DetailedOrPlain", "CaseDetailed", Detailed.serializer(), value))
          else -> CasePlain(json.decodeCase("DetailedOrPlain", "CasePlain", Plain.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: DetailedOrPlain) {
      when(value) {
        is CaseDetailed -> encoder.encodeSerializableValue(Detailed.serializer(), value.value)
        is CasePlain -> encoder.encodeSerializableValue(Plain.serializer(), value.value)
      }
    }
  }
}
