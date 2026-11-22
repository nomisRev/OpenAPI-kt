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

@Serializable(with = PetsOrObjects.Serializer::class)
public sealed interface PetsOrObjects {
  @Serializable
  @JvmInline
  public value class CasePetList(
    public val `value`: List<Pet>,
  ) : PetsOrObjects

  @Serializable
  @JvmInline
  public value class CaseJsonElements(
    public val `value`: JsonArray,
  ) : PetsOrObjects

  public object Serializer : KSerializer<PetsOrObjects> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.PetsOrObjects", PolymorphicKind.SEALED) {
      element("CasePetList", ListSerializer(Pet.serializer()).descriptor)
      element("CaseJsonElements", JsonArray.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): PetsOrObjects {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when {
        value.all { it is JsonObject && "name" in it } -> CasePetList(json.decodeCase("PetsOrObjects", "CasePetList", ListSerializer(Pet.serializer()), value))
        else -> CaseJsonElements(json.decodeCase("PetsOrObjects", "CaseJsonElements", JsonArray.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: PetsOrObjects) {
      when(value) {
        is CasePetList -> encoder.encodeSerializableValue(ListSerializer(Pet.serializer()), value.value)
        is CaseJsonElements -> encoder.encodeSerializableValue(JsonArray.serializer(), value.value)
      }
    }
  }
}
