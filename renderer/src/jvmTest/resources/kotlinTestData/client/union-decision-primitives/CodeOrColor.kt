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
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = CodeOrColor.Serializer::class)
public sealed interface CodeOrColor {
  @Serializable
  @JvmInline
  public value class CaseCode(
    public val `value`: Code,
  ) : CodeOrColor

  @Serializable
  @JvmInline
  public value class CaseColor(
    public val `value`: Color,
  ) : CodeOrColor

  public object Serializer : KSerializer<CodeOrColor> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.CodeOrColor", PolymorphicKind.SEALED) {
      element("CaseCode", Code.serializer().descriptor)
      element("CaseColor", Color.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): CodeOrColor {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseColor(json.decodeCase("CodeOrColor", "CaseColor", Color.serializer(), value))
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseCode(json.decodeCase("CodeOrColor", "CaseCode", Code.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a string or a number")
      }
    }

    override fun serialize(encoder: Encoder, `value`: CodeOrColor) {
      when(value) {
        is CaseCode -> encoder.encodeSerializableValue(Code.serializer(), value.value)
        is CaseColor -> encoder.encodeSerializableValue(Color.serializer(), value.value)
      }
    }
  }
}
