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

@Serializable(with = ColorOrSizeOrAnything.Serializer::class)
public sealed interface ColorOrSizeOrAnything {
  @Serializable
  @JvmInline
  public value class CaseColor(
    public val `value`: Color,
  ) : ColorOrSizeOrAnything

  @Serializable
  @JvmInline
  public value class CaseSize(
    public val `value`: Size,
  ) : ColorOrSizeOrAnything

  @Serializable
  @JvmInline
  public value class CaseJsonElement(
    public val `value`: JsonElement,
  ) : ColorOrSizeOrAnything

  public object Serializer : KSerializer<ColorOrSizeOrAnything> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.ColorOrSizeOrAnything", PolymorphicKind.SEALED) {
      element("CaseColor", Color.serializer().descriptor)
      element("CaseSize", Size.serializer().descriptor)
      element("CaseJsonElement", JsonElement.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ColorOrSizeOrAnything {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> when (value.content) {
          "small", "large" -> when {
            admitsSize(value, json, true) -> CaseSize(json.decodeCase("ColorOrSizeOrAnything", "CaseSize", Size.serializer(), value))
            admitsColor(value, json, true) -> CaseColor(json.decodeCase("ColorOrSizeOrAnything", "CaseColor", Color.serializer(), value))
            admitsSize(value, json, false) -> CaseSize(json.decodeCase("ColorOrSizeOrAnything", "CaseSize", Size.serializer(), value))
            admitsColor(value, json, false) -> CaseColor(json.decodeCase("ColorOrSizeOrAnything", "CaseColor", Color.serializer(), value))
            else -> CaseJsonElement(json.decodeCase("ColorOrSizeOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
          }
          else -> when {
            admitsColor(value, json, true) -> CaseColor(json.decodeCase("ColorOrSizeOrAnything", "CaseColor", Color.serializer(), value))
            admitsSize(value, json, true) -> CaseSize(json.decodeCase("ColorOrSizeOrAnything", "CaseSize", Size.serializer(), value))
            admitsColor(value, json, false) -> CaseColor(json.decodeCase("ColorOrSizeOrAnything", "CaseColor", Color.serializer(), value))
            admitsSize(value, json, false) -> CaseSize(json.decodeCase("ColorOrSizeOrAnything", "CaseSize", Size.serializer(), value))
            else -> CaseJsonElement(json.decodeCase("ColorOrSizeOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
          }
        }
        else -> when {
          admitsColor(value, json, true) -> CaseColor(json.decodeCase("ColorOrSizeOrAnything", "CaseColor", Color.serializer(), value))
          admitsSize(value, json, true) -> CaseSize(json.decodeCase("ColorOrSizeOrAnything", "CaseSize", Size.serializer(), value))
          admitsColor(value, json, false) -> CaseColor(json.decodeCase("ColorOrSizeOrAnything", "CaseColor", Color.serializer(), value))
          admitsSize(value, json, false) -> CaseSize(json.decodeCase("ColorOrSizeOrAnything", "CaseSize", Size.serializer(), value))
          else -> CaseJsonElement(json.decodeCase("ColorOrSizeOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: ColorOrSizeOrAnything) {
      when(value) {
        is CaseColor -> encoder.encodeSerializableValue(Color.serializer(), value.value)
        is CaseSize -> encoder.encodeSerializableValue(Size.serializer(), value.value)
        is CaseJsonElement -> encoder.encodeSerializableValue(JsonElement.serializer(), value.value)
      }
    }
  }
}
