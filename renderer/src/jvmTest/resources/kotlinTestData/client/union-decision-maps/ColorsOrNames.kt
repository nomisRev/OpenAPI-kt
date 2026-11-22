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
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = ColorsOrNames.Serializer::class)
public sealed interface ColorsOrNames {
  @Serializable
  @JvmInline
  public value class CaseColorListMap(
    public val `value`: Map<String, Color>,
  ) : ColorsOrNames

  @Serializable
  @JvmInline
  public value class CaseStringsMap(
    public val `value`: Map<String, String>,
  ) : ColorsOrNames

  public object Serializer : KSerializer<ColorsOrNames> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.maps.ColorsOrNames", PolymorphicKind.SEALED) {
      element("CaseColorListMap", MapSerializer(String.serializer(), Color.serializer()).descriptor)
      element("CaseStringsMap", MapSerializer(String.serializer(), String.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): ColorsOrNames {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val first = value.values.firstOrNull()) {
        null -> CaseColorListMap(json.decodeCase("ColorsOrNames", "CaseColorListMap", MapSerializer(String.serializer(), Color.serializer()), value))
        else -> when {
          !(first is JsonPrimitive && first.isString) -> throw UnionSerializationException(value, "expected the first value to be a string")
          else -> when {
            value.values.all { it is JsonPrimitive && it.isString && it.content in setOf("red", "green") } -> CaseColorListMap(json.decodeCase("ColorsOrNames", "CaseColorListMap", MapSerializer(String.serializer(), Color.serializer()), value))
            else -> CaseStringsMap(json.decodeCase("ColorsOrNames", "CaseStringsMap", MapSerializer(String.serializer(), String.serializer()), value))
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: ColorsOrNames) {
      when(value) {
        is CaseColorListMap -> encoder.encodeSerializableValue(MapSerializer(String.serializer(), Color.serializer()), value.value)
        is CaseStringsMap -> encoder.encodeSerializableValue(MapSerializer(String.serializer(), String.serializer()), value.value)
      }
    }
  }
}
