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

@Serializable(with = CatsOrDogs.Serializer::class)
public sealed interface CatsOrDogs {
  @Serializable
  @JvmInline
  public value class CaseCatList(
    public val `value`: List<Cat>,
  ) : CatsOrDogs

  @Serializable
  @JvmInline
  public value class CaseDogList(
    public val `value`: List<Dog>,
  ) : CatsOrDogs

  public object Serializer : KSerializer<CatsOrDogs> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.CatsOrDogs", PolymorphicKind.SEALED) {
      element("CaseCatList", ListSerializer(Cat.serializer()).descriptor)
      element("CaseDogList", ListSerializer(Dog.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): CatsOrDogs {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CaseCatList(json.decodeCase("CatsOrDogs", "CaseCatList", ListSerializer(Cat.serializer()), value))
        else -> when {
          first !is JsonObject -> throw UnionSerializationException(value, "expected the first element to be an object")
          "meow" in first -> when {
            (value as? JsonArray)?.all { item -> admitsCat(item, json, true) } == true -> CaseCatList(json.decodeCase("CatsOrDogs", "CaseCatList", ListSerializer(Cat.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsDog(item, json, true) } == true -> CaseDogList(json.decodeCase("CatsOrDogs", "CaseDogList", ListSerializer(Dog.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsCat(item, json, false) } == true -> CaseCatList(json.decodeCase("CatsOrDogs", "CaseCatList", ListSerializer(Cat.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsDog(item, json, false) } == true -> CaseDogList(json.decodeCase("CatsOrDogs", "CaseDogList", ListSerializer(Dog.serializer()), value))
            else -> CaseCatList(json.decodeCase("CatsOrDogs", "CaseCatList", ListSerializer(Cat.serializer()), value))
          }
          "bark" in first -> when {
            (value as? JsonArray)?.all { item -> admitsDog(item, json, true) } == true -> CaseDogList(json.decodeCase("CatsOrDogs", "CaseDogList", ListSerializer(Dog.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsCat(item, json, true) } == true -> CaseCatList(json.decodeCase("CatsOrDogs", "CaseCatList", ListSerializer(Cat.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsDog(item, json, false) } == true -> CaseDogList(json.decodeCase("CatsOrDogs", "CaseDogList", ListSerializer(Dog.serializer()), value))
            (value as? JsonArray)?.all { item -> admitsCat(item, json, false) } == true -> CaseCatList(json.decodeCase("CatsOrDogs", "CaseCatList", ListSerializer(Cat.serializer()), value))
            else -> CaseDogList(json.decodeCase("CatsOrDogs", "CaseDogList", ListSerializer(Dog.serializer()), value))
          }
          else -> throw UnionSerializationException(value, "expected the first element to have one of the keys [meow, bark]")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: CatsOrDogs) {
      when(value) {
        is CaseCatList -> encoder.encodeSerializableValue(ListSerializer(Cat.serializer()), value.value)
        is CaseDogList -> encoder.encodeSerializableValue(ListSerializer(Dog.serializer()), value.value)
      }
    }
  }
}
