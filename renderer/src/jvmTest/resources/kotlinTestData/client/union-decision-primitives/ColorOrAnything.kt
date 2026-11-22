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

@Serializable(with = ColorOrAnything.Serializer::class)
public sealed interface ColorOrAnything {
  @Serializable
  @JvmInline
  public value class CaseColor(
    public val `value`: Color,
  ) : ColorOrAnything

  @Serializable
  @JvmInline
  public value class CaseJsonElement(
    public val `value`: JsonElement,
  ) : ColorOrAnything

  public object Serializer : KSerializer<ColorOrAnything> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.ColorOrAnything", PolymorphicKind.SEALED) {
      element("CaseColor", Color.serializer().descriptor)
      element("CaseJsonElement", JsonElement.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ColorOrAnything {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> when {
          admitsColor(value, json, false) -> CaseColor(json.decodeCase("ColorOrAnything", "CaseColor", Color.serializer(), value))
          else -> CaseJsonElement(json.decodeCase("ColorOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
        }
        else -> when {
          admitsColor(value, json, false) -> CaseColor(json.decodeCase("ColorOrAnything", "CaseColor", Color.serializer(), value))
          else -> CaseJsonElement(json.decodeCase("ColorOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: ColorOrAnything) {
      when(value) {
        is CaseColor -> encoder.encodeSerializableValue(Color.serializer(), value.value)
        is CaseJsonElement -> encoder.encodeSerializableValue(JsonElement.serializer(), value.value)
      }
    }
  }
}
