package io.github.nomisrev.render.test.client.union.decision.arrays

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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = NamesOrPetsOrAnything.Serializer::class)
public sealed interface NamesOrPetsOrAnything {
  @Serializable
  @JvmInline
  public value class CaseStrings(
    public val `value`: List<String>,
  ) : NamesOrPetsOrAnything

  @Serializable
  @JvmInline
  public value class CasePetList(
    public val `value`: List<Pet>,
  ) : NamesOrPetsOrAnything

  @Serializable
  @JvmInline
  public value class CaseJsonElement(
    public val `value`: JsonElement,
  ) : NamesOrPetsOrAnything

  public object Serializer : KSerializer<NamesOrPetsOrAnything> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.NamesOrPetsOrAnything", PolymorphicKind.SEALED) {
      element("CaseStrings", ListSerializer(String.serializer()).descriptor)
      element("CasePetList", ListSerializer(Pet.serializer()).descriptor)
      element("CaseJsonElement", JsonElement.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): NamesOrPetsOrAnything {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonArray -> when (val first = value.firstOrNull()) {
          null -> when {
            (value as? JsonArray)?.all { item -> admitsString(item, json, true) } == true -> CaseStrings(json.decodeCase("NamesOrPetsOrAnything", "CaseStrings", ListSerializer(String.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsPet(item, json, true) } == true -> CasePetList(json.decodeCase("NamesOrPetsOrAnything", "CasePetList", ListSerializer(Pet.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsString(item, json, false) } == true -> CaseStrings(json.decodeCase("NamesOrPetsOrAnything", "CaseStrings", ListSerializer(String.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsPet(item, json, false) } == true -> CasePetList(json.decodeCase("NamesOrPetsOrAnything", "CasePetList", ListSerializer(Pet.serializer()), value))
            else -> CaseJsonElement(json.decodeCase("NamesOrPetsOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
          }
          else -> when {
            first is JsonPrimitive && first.isString -> when {
              (value as? JsonArray)?.all { item -> admitsString(item, json, false) } == true -> CaseStrings(json.decodeCase("NamesOrPetsOrAnything", "CaseStrings", ListSerializer(String.serializer()), value))
              else -> CaseJsonElement(json.decodeCase("NamesOrPetsOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
            }
            first is JsonObject -> when {
              (value as? JsonArray)?.all { item -> admitsPet(item, json, false) } == true -> CasePetList(json.decodeCase("NamesOrPetsOrAnything", "CasePetList", ListSerializer(Pet.serializer()), value))
              else -> CaseJsonElement(json.decodeCase("NamesOrPetsOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
            }
            else -> when {
              (value as? JsonArray)?.all { item -> admitsPet(item, json, true) } == true -> CasePetList(json.decodeCase("NamesOrPetsOrAnything", "CasePetList", ListSerializer(Pet.serializer()), value))
              (value as? JsonArray)?.all { item -> admitsString(item, json, true) } == true -> CaseStrings(json.decodeCase("NamesOrPetsOrAnything", "CaseStrings", ListSerializer(String.serializer()), value))
              (value as? JsonArray)?.all { item -> admitsPet(item, json, false) } == true -> CasePetList(json.decodeCase("NamesOrPetsOrAnything", "CasePetList", ListSerializer(Pet.serializer()), value))
              (value as? JsonArray)?.all { item -> admitsString(item, json, false) } == true -> CaseStrings(json.decodeCase("NamesOrPetsOrAnything", "CaseStrings", ListSerializer(String.serializer()), value))
              else -> CaseJsonElement(json.decodeCase("NamesOrPetsOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
            }
          }
        }
        else -> when {
          (value as? JsonArray)?.all { item -> admitsPet(item, json, true) } == true -> CasePetList(json.decodeCase("NamesOrPetsOrAnything", "CasePetList", ListSerializer(Pet.serializer()), value))
          (value as? JsonArray)?.all { item -> admitsString(item, json, true) } == true -> CaseStrings(json.decodeCase("NamesOrPetsOrAnything", "CaseStrings", ListSerializer(String.serializer()), value))
          (value as? JsonArray)?.all { item -> admitsPet(item, json, false) } == true -> CasePetList(json.decodeCase("NamesOrPetsOrAnything", "CasePetList", ListSerializer(Pet.serializer()), value))
          (value as? JsonArray)?.all { item -> admitsString(item, json, false) } == true -> CaseStrings(json.decodeCase("NamesOrPetsOrAnything", "CaseStrings", ListSerializer(String.serializer()), value))
          else -> CaseJsonElement(json.decodeCase("NamesOrPetsOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: NamesOrPetsOrAnything) {
      when(value) {
        is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
        is CasePetList -> encoder.encodeSerializableValue(ListSerializer(Pet.serializer()), value.value)
        is CaseJsonElement -> encoder.encodeSerializableValue(JsonElement.serializer(), value.value)
      }
    }
  }
}
