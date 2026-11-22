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

@Serializable(with = NameOrNamesOrPets.Serializer::class)
public sealed interface NameOrNamesOrPets {
  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : NameOrNamesOrPets

  @Serializable
  @JvmInline
  public value class CaseStrings(
    public val `value`: List<String>,
  ) : NameOrNamesOrPets

  @Serializable
  @JvmInline
  public value class CasePetList(
    public val `value`: List<Pet>,
  ) : NameOrNamesOrPets

  public object Serializer : KSerializer<NameOrNamesOrPets> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.NameOrNamesOrPets", PolymorphicKind.SEALED) {
      element("CaseString", String.serializer().descriptor)
      element("CaseStrings", ListSerializer(String.serializer()).descriptor)
      element("CasePetList", ListSerializer(Pet.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): NameOrNamesOrPets {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("NameOrNamesOrPets", "CaseString", String.serializer(), value))
        value is JsonArray -> when (val first = value.firstOrNull()) {
          null -> CaseStrings(json.decodeCase("NameOrNamesOrPets", "CaseStrings", ListSerializer(String.serializer()), value))
          else -> when {
            first is JsonPrimitive && first.isString -> CaseStrings(json.decodeCase("NameOrNamesOrPets", "CaseStrings", ListSerializer(String.serializer()), value))
            first is JsonObject -> CasePetList(json.decodeCase("NameOrNamesOrPets", "CasePetList", ListSerializer(Pet.serializer()), value))
            else -> throw UnionSerializationException(value, "expected the first element to be a string or an object")
          }
        }
        else -> throw UnionSerializationException(value, "expected a string or an array")
      }
    }

    override fun serialize(encoder: Encoder, `value`: NameOrNamesOrPets) {
      when(value) {
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
        is CasePetList -> encoder.encodeSerializableValue(ListSerializer(Pet.serializer()), value.value)
      }
    }
  }
}
