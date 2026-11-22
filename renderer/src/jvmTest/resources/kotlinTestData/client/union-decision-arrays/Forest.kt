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
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Forest.Serializer::class)
public sealed interface Forest {
  @Serializable
  @JvmInline
  public value class CaseStrings(
    public val `value`: List<String>,
  ) : Forest

  @Serializable
  @JvmInline
  public value class CaseForestList(
    public val `value`: List<Forest>,
  ) : Forest

  public object Serializer : KSerializer<Forest> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.Forest", PolymorphicKind.SEALED) {
      element("CaseStrings", ListSerializer(String.serializer()).descriptor)
      element("CaseForestList", deferredDescriptor { ListSerializer(Forest.serializer()).descriptor })
    }

    override fun deserialize(decoder: Decoder): Forest {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CaseStrings(json.decodeCase("Forest", "CaseStrings", ListSerializer(String.serializer()), value))
        else -> when {
          first is JsonPrimitive && first.isString -> CaseStrings(json.decodeCase("Forest", "CaseStrings", ListSerializer(String.serializer()), value))
          first is JsonArray -> CaseForestList(json.decodeCase("Forest", "CaseForestList", ListSerializer(Forest.serializer()), value))
          else -> throw UnionSerializationException(value, "expected the first element to be a string or an array")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Forest) {
      when(value) {
        is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
        is CaseForestList -> encoder.encodeSerializableValue(ListSerializer(Forest.serializer()), value.value)
      }
    }
  }
}

internal fun admitsForest(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (!(value is JsonArray)) return false
  return when (val first = value.firstOrNull()) {
    null -> (value as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true
    else -> when {
      first is JsonPrimitive && first.isString -> (value as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true
      first is JsonArray -> (value as? JsonArray)?.all { item -> admitsForest(item, json, exact) } == true
      else -> false
    }
  }
}
