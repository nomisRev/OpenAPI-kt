package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Double
import kotlin.Int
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

@Serializable(with = SmallOrAmount.Serializer::class)
public sealed interface SmallOrAmount {
  @Serializable
  @JvmInline
  public value class CaseInt(
    public val `value`: Int,
  ) : SmallOrAmount

  @Serializable
  @JvmInline
  public value class CaseDouble(
    public val `value`: Double,
  ) : SmallOrAmount

  public object Serializer : KSerializer<SmallOrAmount> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.SmallOrAmount", PolymorphicKind.SEALED) {
      element("CaseInt", Int.serializer().descriptor)
      element("CaseDouble", Double.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): SmallOrAmount {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && !value.isString && value.doubleOrNull != null)) throw UnionSerializationException(value, "expected a number")
      return when {
        value.intOrNull != null -> CaseInt(json.decodeCase("SmallOrAmount", "CaseInt", Int.serializer(), value))
        else -> CaseDouble(json.decodeCase("SmallOrAmount", "CaseDouble", Double.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: SmallOrAmount) {
      when(value) {
        is CaseInt -> encoder.encodeSerializableValue(Int.serializer(), value.value)
        is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
      }
    }
  }
}
