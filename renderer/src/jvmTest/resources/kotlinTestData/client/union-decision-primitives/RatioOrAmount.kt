package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Double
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

@Serializable(with = RatioOrAmount.Serializer::class)
public sealed interface RatioOrAmount {
  @Serializable
  @JvmInline
  public value class CaseRatio(
    public val `value`: Ratio,
  ) : RatioOrAmount

  @Serializable
  @JvmInline
  public value class CaseDouble(
    public val `value`: Double,
  ) : RatioOrAmount

  public object Serializer : KSerializer<RatioOrAmount> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.RatioOrAmount", PolymorphicKind.SEALED) {
      element("CaseRatio", Ratio.serializer().descriptor)
      element("CaseDouble", Double.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): RatioOrAmount {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && !value.isString && value.doubleOrNull != null)) throw UnionSerializationException(value, "expected a number")
      return when (value.doubleOrNull) {
        0.5, 1.5 -> CaseRatio(json.decodeCase("RatioOrAmount", "CaseRatio", Ratio.serializer(), value))
        else -> CaseDouble(json.decodeCase("RatioOrAmount", "CaseDouble", Double.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: RatioOrAmount) {
      when(value) {
        is CaseRatio -> encoder.encodeSerializableValue(Ratio.serializer(), value.value)
        is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
      }
    }
  }
}
