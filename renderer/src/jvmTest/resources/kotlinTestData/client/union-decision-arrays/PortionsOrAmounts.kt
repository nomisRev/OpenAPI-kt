package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Double
import kotlin.OptIn
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull

@Serializable(with = PortionsOrAmounts.Serializer::class)
public sealed interface PortionsOrAmounts {
  @Serializable
  @JvmInline
  public value class CasePortionList(
    public val `value`: List<Portion>,
  ) : PortionsOrAmounts

  @Serializable
  @JvmInline
  public value class CaseDoubles(
    public val `value`: List<Double>,
  ) : PortionsOrAmounts

  public object Serializer : KSerializer<PortionsOrAmounts> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.PortionsOrAmounts", PolymorphicKind.SEALED) {
      element("CasePortionList", ListSerializer(Portion.serializer()).descriptor)
      element("CaseDoubles", ListSerializer(Double.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): PortionsOrAmounts {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CasePortionList(json.decodeCase("PortionsOrAmounts", "CasePortionList", ListSerializer(Portion.serializer()), value))
        else -> when {
          !(first is JsonPrimitive && !first.isString && first.doubleOrNull != null) -> throw UnionSerializationException(value, "expected the first element to be a number")
          else -> when {
            value.all { it is JsonPrimitive && !it.isString && it.doubleOrNull != null && it.floatOrNull in setOf(0.25f, 1.0f) } -> CasePortionList(json.decodeCase("PortionsOrAmounts", "CasePortionList", ListSerializer(Portion.serializer()), value))
            else -> CaseDoubles(json.decodeCase("PortionsOrAmounts", "CaseDoubles", ListSerializer(Double.serializer()), value))
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: PortionsOrAmounts) {
      when(value) {
        is CasePortionList -> encoder.encodeSerializableValue(ListSerializer(Portion.serializer()), value.value)
        is CaseDoubles -> encoder.encodeSerializableValue(ListSerializer(Double.serializer()), value.value)
      }
    }
  }
}
