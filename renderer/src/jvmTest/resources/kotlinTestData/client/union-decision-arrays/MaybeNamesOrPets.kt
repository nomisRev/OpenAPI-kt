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
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = MaybeNamesOrPets.Serializer::class)
public sealed interface MaybeNamesOrPets {
  @Serializable
  @JvmInline
  public value class CaseStrings(
    public val `value`: List<String?>,
  ) : MaybeNamesOrPets

  @Serializable
  @JvmInline
  public value class CasePetList(
    public val `value`: List<Pet>,
  ) : MaybeNamesOrPets

  public object Serializer : KSerializer<MaybeNamesOrPets> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.MaybeNamesOrPets", PolymorphicKind.SEALED) {
      element("CaseStrings", ListSerializer(String.serializer().nullable).descriptor)
      element("CasePetList", ListSerializer(Pet.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): MaybeNamesOrPets {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CaseStrings(json.decodeCase("MaybeNamesOrPets", "CaseStrings", ListSerializer(String.serializer().nullable), value))
        else -> when {
          (first is JsonPrimitive && first.isString) || first is JsonNull -> CaseStrings(json.decodeCase("MaybeNamesOrPets", "CaseStrings", ListSerializer(String.serializer().nullable), value))
          first is JsonObject -> CasePetList(json.decodeCase("MaybeNamesOrPets", "CasePetList", ListSerializer(Pet.serializer()), value))
          else -> throw UnionSerializationException(value, "expected the first element to be a string, null or an object")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: MaybeNamesOrPets) {
      when(value) {
        is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer().nullable), value.value)
        is CasePetList -> encoder.encodeSerializableValue(ListSerializer(Pet.serializer()), value.value)
      }
    }
  }
}
