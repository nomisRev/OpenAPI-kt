package io.github.nomisrev.render.test.client.union.decision.properties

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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = KnownOrCustom.Serializer::class)
public sealed interface KnownOrCustom {
  @Serializable
  @JvmInline
  public value class CaseKnown(
    public val `value`: Known,
  ) : KnownOrCustom

  @Serializable
  @JvmInline
  public value class CaseCustom(
    public val `value`: Custom,
  ) : KnownOrCustom

  public object Serializer : KSerializer<KnownOrCustom> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.KnownOrCustom", PolymorphicKind.SEALED) {
      element("CaseKnown", Known.serializer().descriptor)
      element("CaseCustom", Custom.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): KnownOrCustom {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val level = value["level"]) {
        null, JsonNull -> when {
          admitsKnown(value, json, true) -> CaseKnown(json.decodeCase("KnownOrCustom", "CaseKnown", Known.serializer(), value))
          admitsCustom(value, json, true) -> CaseCustom(json.decodeCase("KnownOrCustom", "CaseCustom", Custom.serializer(), value))
          admitsKnown(value, json, false) -> CaseKnown(json.decodeCase("KnownOrCustom", "CaseKnown", Known.serializer(), value))
          admitsCustom(value, json, false) -> CaseCustom(json.decodeCase("KnownOrCustom", "CaseCustom", Custom.serializer(), value))
          else -> CaseKnown(json.decodeCase("KnownOrCustom", "CaseKnown", Known.serializer(), value))
        }
        else -> when {
          !(level is JsonPrimitive && level.isString) -> throw UnionSerializationException(value, "expected 'level' to be a string")
          else -> when (level.content) {
            "low", "high" -> CaseKnown(json.decodeCase("KnownOrCustom", "CaseKnown", Known.serializer(), value))
            else -> CaseCustom(json.decodeCase("KnownOrCustom", "CaseCustom", Custom.serializer(), value))
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: KnownOrCustom) {
      when(value) {
        is CaseKnown -> encoder.encodeSerializableValue(Known.serializer(), value.value)
        is CaseCustom -> encoder.encodeSerializableValue(Custom.serializer(), value.value)
      }
    }
  }
}
