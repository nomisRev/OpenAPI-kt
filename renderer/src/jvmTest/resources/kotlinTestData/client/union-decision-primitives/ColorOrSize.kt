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

@Serializable(with = ColorOrSize.Serializer::class)
public sealed interface ColorOrSize {
  @Serializable
  @JvmInline
  public value class CaseColor(
    public val `value`: Color,
  ) : ColorOrSize

  @Serializable
  @JvmInline
  public value class CaseSize(
    public val `value`: Size,
  ) : ColorOrSize

  public object Serializer : KSerializer<ColorOrSize> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.ColorOrSize", PolymorphicKind.SEALED) {
      element("CaseColor", Color.serializer().descriptor)
      element("CaseSize", Size.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ColorOrSize {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
      return when (value.content) {
        "red", "green" -> CaseColor(json.decodeCase("ColorOrSize", "CaseColor", Color.serializer(), value))
        "small", "large" -> CaseSize(json.decodeCase("ColorOrSize", "CaseSize", Size.serializer(), value))
        else -> throw UnionSerializationException(value, "expected one of [red, green, small, large]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: ColorOrSize) {
      when(value) {
        is CaseColor -> encoder.encodeSerializableValue(Color.serializer(), value.value)
        is CaseSize -> encoder.encodeSerializableValue(Size.serializer(), value.value)
      }
    }
  }
}
