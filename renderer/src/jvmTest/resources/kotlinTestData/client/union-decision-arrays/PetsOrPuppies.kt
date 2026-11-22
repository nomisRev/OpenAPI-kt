package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.OptIn
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable(with = PetsOrPuppies.Serializer::class)
public sealed interface PetsOrPuppies {
  @Serializable
  @JvmInline
  public value class CasePetList(
    public val `value`: List<Pet>,
  ) : PetsOrPuppies

  @Serializable
  @JvmInline
  public value class CasePuppyList(
    public val `value`: List<Puppy>,
  ) : PetsOrPuppies

  public object Serializer : KSerializer<PetsOrPuppies> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.PetsOrPuppies", PolymorphicKind.SEALED) {
      element("CasePetList", ListSerializer(Pet.serializer()).descriptor)
      element("CasePuppyList", ListSerializer(Puppy.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): PetsOrPuppies {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CasePetList(json.decodeCase("PetsOrPuppies", "CasePetList", ListSerializer(Pet.serializer()), value))
        else -> when {
          first !is JsonObject -> throw UnionSerializationException(value, "expected the first element to be an object")
          value.any { it is JsonObject && "tricks" in it } -> when {
            (value as? JsonArray)?.all { item -> admitsPuppy(item, json, true) } == true -> CasePuppyList(json.decodeCase("PetsOrPuppies", "CasePuppyList", ListSerializer(Puppy.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsPet(item, json, true) } == true -> CasePetList(json.decodeCase("PetsOrPuppies", "CasePetList", ListSerializer(Pet.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsPuppy(item, json, false) } == true -> CasePuppyList(json.decodeCase("PetsOrPuppies", "CasePuppyList", ListSerializer(Puppy.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsPet(item, json, false) } == true -> CasePetList(json.decodeCase("PetsOrPuppies", "CasePetList", ListSerializer(Pet.serializer()), value))
            else -> CasePuppyList(json.decodeCase("PetsOrPuppies", "CasePuppyList", ListSerializer(Puppy.serializer()), value))
          }
          else -> when {
            (value as? JsonArray)?.all { item -> admitsPet(item, json, true) } == true -> CasePetList(json.decodeCase("PetsOrPuppies", "CasePetList", ListSerializer(Pet.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsPuppy(item, json, true) } == true -> CasePuppyList(json.decodeCase("PetsOrPuppies", "CasePuppyList", ListSerializer(Puppy.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsPet(item, json, false) } == true -> CasePetList(json.decodeCase("PetsOrPuppies", "CasePetList", ListSerializer(Pet.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsPuppy(item, json, false) } == true -> CasePuppyList(json.decodeCase("PetsOrPuppies", "CasePuppyList", ListSerializer(Puppy.serializer()), value))
            else -> CasePetList(json.decodeCase("PetsOrPuppies", "CasePetList", ListSerializer(Pet.serializer()), value))
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: PetsOrPuppies) {
      when(value) {
        is CasePetList -> encoder.encodeSerializableValue(ListSerializer(Pet.serializer()), value.value)
        is CasePuppyList -> encoder.encodeSerializableValue(ListSerializer(Puppy.serializer()), value.value)
      }
    }
  }
}
