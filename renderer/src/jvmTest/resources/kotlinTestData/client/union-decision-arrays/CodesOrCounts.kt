package io.github.nomisrev.render.test.client.union.decision.arrays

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
import kotlinx.serialization.json.longOrNull

@Serializable(with = CodesOrCounts.Serializer::class)
public sealed interface CodesOrCounts {
  @Serializable
  @JvmInline
  public value class CaseCodeList(
    public val `value`: List<Code>,
  ) : CodesOrCounts

  @Serializable
  @JvmInline
  public value class CaseLongs(
    public val `value`: List<Long>,
  ) : CodesOrCounts

  public object Serializer : KSerializer<CodesOrCounts> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.CodesOrCounts", PolymorphicKind.SEALED) {
      element("CaseCodeList", ListSerializer(Code.serializer()).descriptor)
      element("CaseLongs", ListSerializer(Long.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): CodesOrCounts {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CaseCodeList(json.decodeCase("CodesOrCounts", "CaseCodeList", ListSerializer(Code.serializer()), value))
        else -> when {
          !(first is JsonPrimitive && !first.isString && first.doubleOrNull != null) -> throw UnionSerializationException(value, "expected the first element to be a number")
          else -> when {
            value.all { it is JsonPrimitive && !it.isString && it.doubleOrNull != null && it.longOrNull in setOf(300L, 600L) } -> CaseCodeList(json.decodeCase("CodesOrCounts", "CaseCodeList", ListSerializer(Code.serializer()), value))
            else -> CaseLongs(json.decodeCase("CodesOrCounts", "CaseLongs", ListSerializer(Long.serializer()), value))
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: CodesOrCounts) {
      when(value) {
        is CaseCodeList -> encoder.encodeSerializableValue(ListSerializer(Code.serializer()), value.value)
        is CaseLongs -> encoder.encodeSerializableValue(ListSerializer(Long.serializer()), value.value)
      }
    }
  }
}
