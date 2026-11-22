package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Long
import kotlin.OptIn
import kotlin.String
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

@Serializable(with = NamesOrCounts.Serializer::class)
public sealed interface NamesOrCounts {
  @Serializable
  @JvmInline
  public value class CaseStrings(
    public val `value`: List<String>,
  ) : NamesOrCounts

  @Serializable
  @JvmInline
  public value class CaseLongs(
    public val `value`: List<Long>,
  ) : NamesOrCounts

  public object Serializer : KSerializer<NamesOrCounts> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.NamesOrCounts", PolymorphicKind.SEALED) {
      element("CaseStrings", ListSerializer(String.serializer()).descriptor)
      element("CaseLongs", ListSerializer(Long.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): NamesOrCounts {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CaseStrings(json.decodeCase("NamesOrCounts", "CaseStrings", ListSerializer(String.serializer()), value))
        else -> when {
          first is JsonPrimitive && first.isString -> CaseStrings(json.decodeCase("NamesOrCounts", "CaseStrings", ListSerializer(String.serializer()), value))
          first is JsonPrimitive && !first.isString && first.doubleOrNull != null -> CaseLongs(json.decodeCase("NamesOrCounts", "CaseLongs", ListSerializer(Long.serializer()), value))
          else -> throw UnionSerializationException(value, "expected the first element to be a string or a number")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: NamesOrCounts) {
      when(value) {
        is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
        is CaseLongs -> encoder.encodeSerializableValue(ListSerializer(Long.serializer()), value.value)
      }
    }
  }
}
