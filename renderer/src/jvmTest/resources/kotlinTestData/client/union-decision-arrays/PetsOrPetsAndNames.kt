package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Boolean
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = PetsOrPetsAndNames.Serializer::class)
public sealed interface PetsOrPetsAndNames {
  @Serializable
  @JvmInline
  public value class CasePetList(
    public val `value`: List<Pet>,
  ) : PetsOrPetsAndNames

  @Serializable
  @JvmInline
  public value class CasePetOrStringList(
    public val `value`: List<PetOrString>,
  ) : PetsOrPetsAndNames

  @Serializable(with = PetOrString.Serializer::class)
  public sealed interface PetOrString {
    @Serializable
    @JvmInline
    public value class CasePet(
      public val `value`: Pet,
    ) : PetOrString

    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : PetOrString

    public object Serializer : KSerializer<PetOrString> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.PetsOrPetsAndNames.PetOrString", PolymorphicKind.SEALED) {
        element("CasePet", Pet.serializer().descriptor)
        element("CaseString", String.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): PetOrString {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("PetsOrPetsAndNames.PetOrString", "CaseString", String.serializer(), value))
          value is JsonObject -> CasePet(json.decodeCase("PetsOrPetsAndNames.PetOrString", "CasePet", Pet.serializer(), value))
          else -> throw UnionSerializationException(value, "expected a string or an object")
        }
      }

      override fun serialize(encoder: Encoder, `value`: PetOrString) {
        when(value) {
          is CasePet -> encoder.encodeSerializableValue(Pet.serializer(), value.value)
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        }
      }
    }
  }

  public object Serializer : KSerializer<PetsOrPetsAndNames> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.PetsOrPetsAndNames", PolymorphicKind.SEALED) {
      element("CasePetList", ListSerializer(Pet.serializer()).descriptor)
      element("CasePetOrStringList", ListSerializer(PetOrString.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): PetsOrPetsAndNames {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CasePetList(json.decodeCase("PetsOrPetsAndNames", "CasePetList", ListSerializer(Pet.serializer()), value))
        else -> when {
          first is JsonPrimitive && first.isString -> CasePetOrStringList(json.decodeCase("PetsOrPetsAndNames", "CasePetOrStringList", ListSerializer(PetOrString.serializer()), value))
          first is JsonObject -> when {
            (value as? JsonArray)?.all { item -> admitsPet(item, json, true) } == true -> CasePetList(json.decodeCase("PetsOrPetsAndNames", "CasePetList", ListSerializer(Pet.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsPetsOrPetsAndNames_PetOrString(item, json, true) } == true -> CasePetOrStringList(json.decodeCase("PetsOrPetsAndNames", "CasePetOrStringList", ListSerializer(PetOrString.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsPet(item, json, false) } == true -> CasePetList(json.decodeCase("PetsOrPetsAndNames", "CasePetList", ListSerializer(Pet.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsPetsOrPetsAndNames_PetOrString(item, json, false) } == true -> CasePetOrStringList(json.decodeCase("PetsOrPetsAndNames", "CasePetOrStringList", ListSerializer(PetOrString.serializer()), value))
            else -> throw UnionSerializationException(value, "expected a value that one of [CasePetList, CasePetOrStringList] admits")
          }
          else -> throw UnionSerializationException(value, "expected the first element to be a string or an object")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: PetsOrPetsAndNames) {
      when(value) {
        is CasePetList -> encoder.encodeSerializableValue(ListSerializer(Pet.serializer()), value.value)
        is CasePetOrStringList -> encoder.encodeSerializableValue(ListSerializer(PetOrString.serializer()), value.value)
      }
    }
  }
}

internal fun admitsPetsOrPetsAndNames_PetOrString(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonObject -> admitsPet(value, json, exact)
  else -> false
}
