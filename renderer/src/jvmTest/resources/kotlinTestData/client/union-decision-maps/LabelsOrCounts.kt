package io.github.nomisrev.render.test.client.union.decision.maps

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.Map
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = LabelsOrCounts.Serializer::class)
public sealed interface LabelsOrCounts {
  @Serializable
  @JvmInline
  public value class CaseStringsMap(
    public val `value`: Map<String, String>,
  ) : LabelsOrCounts

  @Serializable
  @JvmInline
  public value class CaseLongsMap(
    public val `value`: Map<String, Long>,
  ) : LabelsOrCounts

  public object Serializer : KSerializer<LabelsOrCounts> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.maps.LabelsOrCounts", PolymorphicKind.SEALED) {
      element("CaseStringsMap", MapSerializer(String.serializer(), String.serializer()).descriptor)
      element("CaseLongsMap", MapSerializer(String.serializer(), Long.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): LabelsOrCounts {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val first = value.values.firstOrNull()) {
        null -> CaseStringsMap(json.decodeCase("LabelsOrCounts", "CaseStringsMap", MapSerializer(String.serializer(), String.serializer()), value))
        else -> when {
          first is JsonPrimitive && first.isString -> CaseStringsMap(json.decodeCase("LabelsOrCounts", "CaseStringsMap", MapSerializer(String.serializer(), String.serializer()), value))
          first is JsonPrimitive && !first.isString && first.doubleOrNull != null -> CaseLongsMap(json.decodeCase("LabelsOrCounts", "CaseLongsMap", MapSerializer(String.serializer(), Long.serializer()), value))
          else -> throw UnionSerializationException(value, "expected the first value to be a string or a number")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: LabelsOrCounts) {
      when(value) {
        is CaseStringsMap -> encoder.encodeSerializableValue(MapSerializer(String.serializer(), String.serializer()), value.value)
        is CaseLongsMap -> encoder.encodeSerializableValue(MapSerializer(String.serializer(), Long.serializer()), value.value)
      }
    }
  }
}
