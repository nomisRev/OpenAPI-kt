package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Double
import kotlin.Int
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
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

@Serializable(with = SmallOrBigOrAmount.Serializer::class)
public sealed interface SmallOrBigOrAmount {
  @Serializable
  @JvmInline
  public value class CaseInt(
    public val `value`: Int,
  ) : SmallOrBigOrAmount

  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : SmallOrBigOrAmount

  @Serializable
  @JvmInline
  public value class CaseDouble(
    public val `value`: Double,
  ) : SmallOrBigOrAmount

  public object Serializer : KSerializer<SmallOrBigOrAmount> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.SmallOrBigOrAmount", PolymorphicKind.SEALED) {
      element("CaseInt", Int.serializer().descriptor)
      element("CaseLong", Long.serializer().descriptor)
      element("CaseDouble", Double.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): SmallOrBigOrAmount {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && !value.isString && value.doubleOrNull != null)) throw UnionSerializationException(value, "expected a number")
      return when {
        value.intOrNull != null -> CaseInt(json.decodeCase("SmallOrBigOrAmount", "CaseInt", Int.serializer(), value))
        value.longOrNull != null -> CaseLong(json.decodeCase("SmallOrBigOrAmount", "CaseLong", Long.serializer(), value))
        else -> CaseDouble(json.decodeCase("SmallOrBigOrAmount", "CaseDouble", Double.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: SmallOrBigOrAmount) {
      when(value) {
        is CaseInt -> encoder.encodeSerializableValue(Int.serializer(), value.value)
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
        is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
      }
    }
  }
}
