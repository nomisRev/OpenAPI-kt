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

@Serializable(with = PetsOrAnimals.Serializer::class)
public sealed interface PetsOrAnimals {
  @Serializable
  @JvmInline
  public value class CasePetList(
    public val `value`: List<Pet>,
  ) : PetsOrAnimals

  @Serializable
  @JvmInline
  public value class CaseAnimalList(
    public val `value`: List<Animal>,
  ) : PetsOrAnimals

  public object Serializer : KSerializer<PetsOrAnimals> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.PetsOrAnimals", PolymorphicKind.SEALED) {
      element("CasePetList", ListSerializer(Pet.serializer()).descriptor)
      element("CaseAnimalList", ListSerializer(Animal.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): PetsOrAnimals {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CasePetList(json.decodeCase("PetsOrAnimals", "CasePetList", ListSerializer(Pet.serializer()), value))
        else -> when {
          first !is JsonObject -> throw UnionSerializationException(value, "expected the first element to be an object")
          else -> CasePetList(json.decodeCase("PetsOrAnimals", "CasePetList", ListSerializer(Pet.serializer()), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: PetsOrAnimals) {
      when(value) {
        is CasePetList -> encoder.encodeSerializableValue(ListSerializer(Pet.serializer()), value.value)
        is CaseAnimalList -> encoder.encodeSerializableValue(ListSerializer(Animal.serializer()), value.value)
      }
    }
  }
}
