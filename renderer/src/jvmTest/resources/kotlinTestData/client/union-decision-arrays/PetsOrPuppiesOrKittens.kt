package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Boolean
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

@Serializable(with = PetsOrPuppiesOrKittens.Serializer::class)
public sealed interface PetsOrPuppiesOrKittens {
  @Serializable
  @JvmInline
  public value class CasePetList(
    public val `value`: List<Pet>,
  ) : PetsOrPuppiesOrKittens

  @Serializable
  @JvmInline
  public value class CasePuppyList(
    public val `value`: List<Puppy>,
  ) : PetsOrPuppiesOrKittens

  @Serializable
  @JvmInline
  public value class CaseKittenList(
    public val `value`: List<Kitten>,
  ) : PetsOrPuppiesOrKittens

  public object Serializer : KSerializer<PetsOrPuppiesOrKittens> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.PetsOrPuppiesOrKittens", PolymorphicKind.SEALED) {
      element("CasePetList", ListSerializer(Pet.serializer()).descriptor)
      element("CasePuppyList", ListSerializer(Puppy.serializer()).descriptor)
      element("CaseKittenList", ListSerializer(Kitten.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): PetsOrPuppiesOrKittens {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      fun admitted(exact: Boolean): PetsOrPuppiesOrKittens? = when {
        (value as? JsonArray)?.all { item -> admitsPuppy(item, json, exact) } == true -> CasePuppyList(json.decodeCase("PetsOrPuppiesOrKittens", "CasePuppyList", ListSerializer(Puppy.serializer()), value))
        (value as? JsonArray)?.all { item -> admitsKitten(item, json, exact) } == true -> CaseKittenList(json.decodeCase("PetsOrPuppiesOrKittens", "CaseKittenList", ListSerializer(Kitten.serializer()), value))
        (value as? JsonArray)?.all { item -> admitsPet(item, json, exact) } == true -> CasePetList(json.decodeCase("PetsOrPuppiesOrKittens", "CasePetList", ListSerializer(Pet.serializer()), value))
        else -> null
      }
      return when (val first = value.firstOrNull()) {
        null -> CasePetList(json.decodeCase("PetsOrPuppiesOrKittens", "CasePetList", ListSerializer(Pet.serializer()), value))
        else -> when {
          first !is JsonObject -> throw UnionSerializationException(value, "expected the first element to be an object")
          value.any { it is JsonObject && "tricks" in it } -> when {
            (value as? JsonArray)?.all { item -> admitsPuppy(item, json, true) } == true -> CasePuppyList(json.decodeCase("PetsOrPuppiesOrKittens", "CasePuppyList", ListSerializer(Puppy.serializer()), value))
            else -> admitted(true) ?: when {
              (value as? JsonArray)?.all { item -> admitsPuppy(item, json, false) } == true -> CasePuppyList(json.decodeCase("PetsOrPuppiesOrKittens", "CasePuppyList", ListSerializer(Puppy.serializer()), value))
              else -> admitted(false) ?: CasePuppyList(json.decodeCase("PetsOrPuppiesOrKittens", "CasePuppyList", ListSerializer(Puppy.serializer()), value))
            }
          }
          value.any { it is JsonObject && "naps" in it } -> when {
            (value as? JsonArray)?.all { item -> admitsKitten(item, json, true) } == true -> CaseKittenList(json.decodeCase("PetsOrPuppiesOrKittens", "CaseKittenList", ListSerializer(Kitten.serializer()), value))
            else -> admitted(true) ?: when {
              (value as? JsonArray)?.all { item -> admitsKitten(item, json, false) } == true -> CaseKittenList(json.decodeCase("PetsOrPuppiesOrKittens", "CaseKittenList", ListSerializer(Kitten.serializer()), value))
              else -> admitted(false) ?: CaseKittenList(json.decodeCase("PetsOrPuppiesOrKittens", "CaseKittenList", ListSerializer(Kitten.serializer()), value))
            }
          }
          else -> when {
            (value as? JsonArray)?.all { item -> admitsPet(item, json, true) } == true -> CasePetList(json.decodeCase("PetsOrPuppiesOrKittens", "CasePetList", ListSerializer(Pet.serializer()), value))
            else -> admitted(true) ?: when {
              (value as? JsonArray)?.all { item -> admitsPet(item, json, false) } == true -> CasePetList(json.decodeCase("PetsOrPuppiesOrKittens", "CasePetList", ListSerializer(Pet.serializer()), value))
              else -> admitted(false) ?: CasePetList(json.decodeCase("PetsOrPuppiesOrKittens", "CasePetList", ListSerializer(Pet.serializer()), value))
            }
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: PetsOrPuppiesOrKittens) {
      when(value) {
        is CasePetList -> encoder.encodeSerializableValue(ListSerializer(Pet.serializer()), value.value)
        is CasePuppyList -> encoder.encodeSerializableValue(ListSerializer(Puppy.serializer()), value.value)
        is CaseKittenList -> encoder.encodeSerializableValue(ListSerializer(Kitten.serializer()), value.value)
      }
    }
  }
}
