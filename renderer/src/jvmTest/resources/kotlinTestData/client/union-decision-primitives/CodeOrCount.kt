package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Long
import kotlin.OptIn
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
import kotlinx.serialization.json.longOrNull

@Serializable(with = CodeOrCount.Serializer::class)
public sealed interface CodeOrCount {
  @Serializable
  @JvmInline
  public value class CaseCode(
    public val `value`: Code,
  ) : CodeOrCount

  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : CodeOrCount

  public object Serializer : KSerializer<CodeOrCount> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.CodeOrCount", PolymorphicKind.SEALED) {
      element("CaseCode", Code.serializer().descriptor)
      element("CaseLong", Long.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): CodeOrCount {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && !value.isString && value.doubleOrNull != null)) throw UnionSerializationException(value, "expected a number")
      return when (value.longOrNull) {
        300L, 600L -> CaseCode(json.decodeCase("CodeOrCount", "CaseCode", Code.serializer(), value))
        else -> CaseLong(json.decodeCase("CodeOrCount", "CaseLong", Long.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: CodeOrCount) {
      when(value) {
        is CaseCode -> encoder.encodeSerializableValue(Code.serializer(), value.value)
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
      }
    }
  }
}
