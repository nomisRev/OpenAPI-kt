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
import kotlinx.serialization.json.floatOrNull

@Serializable(with = QuarterOrAmount.Serializer::class)
public sealed interface QuarterOrAmount {
  @Serializable
  @JvmInline
  public value class CaseQuarter(
    public val `value`: Quarter,
  ) : QuarterOrAmount

  @Serializable
  @JvmInline
  public value class CaseDouble(
    public val `value`: Double,
  ) : QuarterOrAmount

  public object Serializer : KSerializer<QuarterOrAmount> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.QuarterOrAmount", PolymorphicKind.SEALED) {
      element("CaseQuarter", Quarter.serializer().descriptor)
      element("CaseDouble", Double.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): QuarterOrAmount {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && !value.isString && value.doubleOrNull != null)) throw UnionSerializationException(value, "expected a number")
      return when (value.floatOrNull) {
        0.25f -> CaseQuarter(json.decodeCase("QuarterOrAmount", "CaseQuarter", Quarter.serializer(), value))
        else -> CaseDouble(json.decodeCase("QuarterOrAmount", "CaseDouble", Double.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: QuarterOrAmount) {
      when(value) {
        is CaseQuarter -> encoder.encodeSerializableValue(Quarter.serializer(), value.value)
        is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
      }
    }
  }
}
