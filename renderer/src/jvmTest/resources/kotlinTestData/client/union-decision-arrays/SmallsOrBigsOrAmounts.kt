package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Double
import kotlin.Int
import kotlin.Long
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
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

@Serializable(with = SmallsOrBigsOrAmounts.Serializer::class)
public sealed interface SmallsOrBigsOrAmounts {
  @Serializable
  @JvmInline
  public value class CaseInts(
    public val `value`: List<Int>,
  ) : SmallsOrBigsOrAmounts

  @Serializable
  @JvmInline
  public value class CaseLongs(
    public val `value`: List<Long>,
  ) : SmallsOrBigsOrAmounts

  @Serializable
  @JvmInline
  public value class CaseDoubles(
    public val `value`: List<Double>,
  ) : SmallsOrBigsOrAmounts

  public object Serializer : KSerializer<SmallsOrBigsOrAmounts> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.SmallsOrBigsOrAmounts", PolymorphicKind.SEALED) {
      element("CaseInts", ListSerializer(Int.serializer()).descriptor)
      element("CaseLongs", ListSerializer(Long.serializer()).descriptor)
      element("CaseDoubles", ListSerializer(Double.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): SmallsOrBigsOrAmounts {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CaseInts(json.decodeCase("SmallsOrBigsOrAmounts", "CaseInts", ListSerializer(Int.serializer()), value))
        else -> when {
          !(first is JsonPrimitive && !first.isString && first.doubleOrNull != null) -> throw UnionSerializationException(value, "expected the first element to be a number")
          else -> when {
            value.all { it is JsonPrimitive && !it.isString && it.intOrNull != null } -> CaseInts(json.decodeCase("SmallsOrBigsOrAmounts", "CaseInts", ListSerializer(Int.serializer()), value))
            value.all { it is JsonPrimitive && !it.isString && it.longOrNull != null } -> CaseLongs(json.decodeCase("SmallsOrBigsOrAmounts", "CaseLongs", ListSerializer(Long.serializer()), value))
            else -> CaseDoubles(json.decodeCase("SmallsOrBigsOrAmounts", "CaseDoubles", ListSerializer(Double.serializer()), value))
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: SmallsOrBigsOrAmounts) {
      when(value) {
        is CaseInts -> encoder.encodeSerializableValue(ListSerializer(Int.serializer()), value.value)
        is CaseLongs -> encoder.encodeSerializableValue(ListSerializer(Long.serializer()), value.value)
        is CaseDoubles -> encoder.encodeSerializableValue(ListSerializer(Double.serializer()), value.value)
      }
    }
  }
}
