package io.github.nomisrev.render.test.client.union.decision.maps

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

@Serializable(with = PetsOrTags.Serializer::class)
public sealed interface PetsOrTags {
  @Serializable
  @JvmInline
  public value class CasePetListMap(
    public val `value`: Map<String, Pet>,
  ) : PetsOrTags

  @Serializable
  @JvmInline
  public value class CaseStringsMap(
    public val `value`: Map<String, String>,
  ) : PetsOrTags

  public object Serializer : KSerializer<PetsOrTags> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.maps.PetsOrTags", PolymorphicKind.SEALED) {
      element("CasePetListMap", MapSerializer(String.serializer(), Pet.serializer()).descriptor)
      element("CaseStringsMap", MapSerializer(String.serializer(), String.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): PetsOrTags {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val first = value.values.firstOrNull()) {
        null -> CasePetListMap(json.decodeCase("PetsOrTags", "CasePetListMap", MapSerializer(String.serializer(), Pet.serializer()), value))
        else -> when {
          first is JsonPrimitive && first.isString -> CaseStringsMap(json.decodeCase("PetsOrTags", "CaseStringsMap", MapSerializer(String.serializer(), String.serializer()), value))
          first is JsonObject -> CasePetListMap(json.decodeCase("PetsOrTags", "CasePetListMap", MapSerializer(String.serializer(), Pet.serializer()), value))
          else -> throw UnionSerializationException(value, "expected the first value to be a string or an object")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: PetsOrTags) {
      when(value) {
        is CasePetListMap -> encoder.encodeSerializableValue(MapSerializer(String.serializer(), Pet.serializer()), value.value)
        is CaseStringsMap -> encoder.encodeSerializableValue(MapSerializer(String.serializer(), String.serializer()), value.value)
      }
    }
  }
}
