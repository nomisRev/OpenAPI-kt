package io.github.nomisrev.render.test.client.union.decision.primitives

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
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = ColorOrLight.Serializer::class)
public sealed interface ColorOrLight {
  @Serializable
  @JvmInline
  public value class CaseColor(
    public val `value`: Color,
  ) : ColorOrLight

  @Serializable
  @JvmInline
  public value class CaseLight(
    public val `value`: Light,
  ) : ColorOrLight

  public object Serializer : KSerializer<ColorOrLight> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.ColorOrLight", PolymorphicKind.SEALED) {
      element("CaseColor", Color.serializer().descriptor)
      element("CaseLight", Light.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ColorOrLight {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
      return when (value.content) {
        "red" -> CaseColor(json.decodeCase("ColorOrLight", "CaseColor", Color.serializer(), value))
        "green" -> when {
          admitsColor(value, json, true) -> CaseColor(json.decodeCase("ColorOrLight", "CaseColor", Color.serializer(), value))
          admitsLight(value, json, true) -> CaseLight(json.decodeCase("ColorOrLight", "CaseLight", Light.serializer(), value))
          admitsColor(value, json, false) -> CaseColor(json.decodeCase("ColorOrLight", "CaseColor", Color.serializer(), value))
          admitsLight(value, json, false) -> CaseLight(json.decodeCase("ColorOrLight", "CaseLight", Light.serializer(), value))
          else -> CaseColor(json.decodeCase("ColorOrLight", "CaseColor", Color.serializer(), value))
        }
        "amber" -> CaseLight(json.decodeCase("ColorOrLight", "CaseLight", Light.serializer(), value))
        else -> throw UnionSerializationException(value, "expected one of [red, green, amber]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: ColorOrLight) {
      when(value) {
        is CaseColor -> encoder.encodeSerializableValue(Color.serializer(), value.value)
        is CaseLight -> encoder.encodeSerializableValue(Light.serializer(), value.value)
      }
    }
  }
}
