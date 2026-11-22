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
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = MaybeLabelsOrMaybeCounts.Serializer::class)
public sealed interface MaybeLabelsOrMaybeCounts {
  @Serializable
  @JvmInline
  public value class CaseStringsMap(
    public val `value`: Map<String, String?>,
  ) : MaybeLabelsOrMaybeCounts

  @Serializable
  @JvmInline
  public value class CaseLongsMap(
    public val `value`: Map<String, Long?>,
  ) : MaybeLabelsOrMaybeCounts

  public object Serializer : KSerializer<MaybeLabelsOrMaybeCounts> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.maps.MaybeLabelsOrMaybeCounts", PolymorphicKind.SEALED) {
      element("CaseStringsMap", MapSerializer(String.serializer(), String.serializer().nullable).descriptor)
      element("CaseLongsMap", MapSerializer(String.serializer(), Long.serializer().nullable).descriptor)
    }

    override fun deserialize(decoder: Decoder): MaybeLabelsOrMaybeCounts {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val first = value.values.firstOrNull { it !is JsonNull }) {
        null -> CaseStringsMap(json.decodeCase("MaybeLabelsOrMaybeCounts", "CaseStringsMap", MapSerializer(String.serializer(), String.serializer().nullable), value))
        else -> when {
          first is JsonPrimitive && first.isString -> CaseStringsMap(json.decodeCase("MaybeLabelsOrMaybeCounts", "CaseStringsMap", MapSerializer(String.serializer(), String.serializer().nullable), value))
          first is JsonPrimitive && !first.isString && first.doubleOrNull != null -> CaseLongsMap(json.decodeCase("MaybeLabelsOrMaybeCounts", "CaseLongsMap", MapSerializer(String.serializer(), Long.serializer().nullable), value))
          else -> throw UnionSerializationException(value, "expected the first value that is not null to be a string or a number")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: MaybeLabelsOrMaybeCounts) {
      when(value) {
        is CaseStringsMap -> encoder.encodeSerializableValue(MapSerializer(String.serializer(), String.serializer().nullable), value.value)
        is CaseLongsMap -> encoder.encodeSerializableValue(MapSerializer(String.serializer(), Long.serializer().nullable), value.value)
      }
    }
  }
}
