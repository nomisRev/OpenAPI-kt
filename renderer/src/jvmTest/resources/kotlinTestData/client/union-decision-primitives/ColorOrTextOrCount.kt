package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Long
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
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = ColorOrTextOrCount.Serializer::class)
public sealed interface ColorOrTextOrCount {
  @Serializable
  @JvmInline
  public value class CaseColor(
    public val `value`: Color,
  ) : ColorOrTextOrCount

  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : ColorOrTextOrCount

  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : ColorOrTextOrCount

  public object Serializer : KSerializer<ColorOrTextOrCount> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.ColorOrTextOrCount", PolymorphicKind.SEALED) {
      element("CaseColor", Color.serializer().descriptor)
      element("CaseString", String.serializer().descriptor)
      element("CaseLong", Long.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ColorOrTextOrCount {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> when (value.content) {
          "red", "green" -> CaseColor(json.decodeCase("ColorOrTextOrCount", "CaseColor", Color.serializer(), value))
          else -> CaseString(json.decodeCase("ColorOrTextOrCount", "CaseString", String.serializer(), value))
        }
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("ColorOrTextOrCount", "CaseLong", Long.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a string or a number")
      }
    }

    override fun serialize(encoder: Encoder, `value`: ColorOrTextOrCount) {
      when(value) {
        is CaseColor -> encoder.encodeSerializableValue(Color.serializer(), value.value)
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
      }
    }
  }
}
