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

@Serializable(with = CatsOrDogs.Serializer::class)
public sealed interface CatsOrDogs {
  @Serializable
  @JvmInline
  public value class CaseCatListMap(
    public val `value`: Map<String, Cat>,
  ) : CatsOrDogs

  @Serializable
  @JvmInline
  public value class CaseDogListMap(
    public val `value`: Map<String, Dog>,
  ) : CatsOrDogs

  public object Serializer : KSerializer<CatsOrDogs> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.maps.CatsOrDogs", PolymorphicKind.SEALED) {
      element("CaseCatListMap", MapSerializer(String.serializer(), Cat.serializer()).descriptor)
      element("CaseDogListMap", MapSerializer(String.serializer(), Dog.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): CatsOrDogs {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val first = value.values.firstOrNull()) {
        null -> CaseCatListMap(json.decodeCase("CatsOrDogs", "CaseCatListMap", MapSerializer(String.serializer(), Cat.serializer()), value))
        else -> when {
          first !is JsonObject -> throw UnionSerializationException(value, "expected the first value to be an object")
          "meows" in first -> when {
            (value as? JsonObject)?.values?.all { item -> admitsCat(item, json, true) } == true -> CaseCatListMap(json.decodeCase("CatsOrDogs", "CaseCatListMap", MapSerializer(String.serializer(), Cat.serializer()), value))
            (value as? JsonObject)?.values?.all { item -> admitsDog(item, json, true) } == true -> CaseDogListMap(json.decodeCase("CatsOrDogs", "CaseDogListMap", MapSerializer(String.serializer(), Dog.serializer()), value))
            (value as? JsonObject)?.values?.all { item -> admitsCat(item, json, false) } == true -> CaseCatListMap(json.decodeCase("CatsOrDogs", "CaseCatListMap", MapSerializer(String.serializer(), Cat.serializer()), value))
            (value as? JsonObject)?.values?.all { item -> admitsDog(item, json, false) } == true -> CaseDogListMap(json.decodeCase("CatsOrDogs", "CaseDogListMap", MapSerializer(String.serializer(), Dog.serializer()), value))
            else -> CaseCatListMap(json.decodeCase("CatsOrDogs", "CaseCatListMap", MapSerializer(String.serializer(), Cat.serializer()), value))
          }
          "barks" in first -> when {
            (value as? JsonObject)?.values?.all { item -> admitsDog(item, json, true) } == true -> CaseDogListMap(json.decodeCase("CatsOrDogs", "CaseDogListMap", MapSerializer(String.serializer(), Dog.serializer()), value))
            (value as? JsonObject)?.values?.all { item -> admitsCat(item, json, true) } == true -> CaseCatListMap(json.decodeCase("CatsOrDogs", "CaseCatListMap", MapSerializer(String.serializer(), Cat.serializer()), value))
            (value as? JsonObject)?.values?.all { item -> admitsDog(item, json, false) } == true -> CaseDogListMap(json.decodeCase("CatsOrDogs", "CaseDogListMap", MapSerializer(String.serializer(), Dog.serializer()), value))
            (value as? JsonObject)?.values?.all { item -> admitsCat(item, json, false) } == true -> CaseCatListMap(json.decodeCase("CatsOrDogs", "CaseCatListMap", MapSerializer(String.serializer(), Cat.serializer()), value))
            else -> CaseDogListMap(json.decodeCase("CatsOrDogs", "CaseDogListMap", MapSerializer(String.serializer(), Dog.serializer()), value))
          }
          else -> throw UnionSerializationException(value, "expected the first value to have one of the keys [meows, barks]")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: CatsOrDogs) {
      when(value) {
        is CaseCatListMap -> encoder.encodeSerializableValue(MapSerializer(String.serializer(), Cat.serializer()), value.value)
        is CaseDogListMap -> encoder.encodeSerializableValue(MapSerializer(String.serializer(), Dog.serializer()), value.value)
      }
    }
  }
}
