package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.OptIn
import kotlin.String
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

@Serializable(with = ColorOrText.Serializer::class)
public sealed interface ColorOrText {
  @Serializable
  @JvmInline
  public value class CaseColor(
    public val `value`: Color,
  ) : ColorOrText

  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : ColorOrText

  public object Serializer : KSerializer<ColorOrText> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.ColorOrText", PolymorphicKind.SEALED) {
      element("CaseColor", Color.serializer().descriptor)
      element("CaseString", String.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ColorOrText {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
      return when (value.content) {
        "red", "green" -> CaseColor(json.decodeCase("ColorOrText", "CaseColor", Color.serializer(), value))
        else -> CaseString(json.decodeCase("ColorOrText", "CaseString", String.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: ColorOrText) {
      when(value) {
        is CaseColor -> encoder.encodeSerializableValue(Color.serializer(), value.value)
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
      }
    }
  }
}
