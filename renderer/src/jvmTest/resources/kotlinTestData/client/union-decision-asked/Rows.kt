package io.github.nomisrev.render.test.client.union.decision.asked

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

@Serializable(with = Rows.Serializer::class)
public sealed interface Rows {
  @Serializable
  @JvmInline
  public value class CaseColorListList(
    public val `value`: List<List<Color>>,
  ) : Rows

  @Serializable
  @JvmInline
  public value class CaseStringsList(
    public val `value`: List<List<String>>,
  ) : Rows

  public object Serializer : KSerializer<Rows> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.asked.Rows", PolymorphicKind.SEALED) {
      element("CaseColorListList", ListSerializer(ListSerializer(Color.serializer())).descriptor)
      element("CaseStringsList", ListSerializer(ListSerializer(String.serializer())).descriptor)
    }

    override fun deserialize(decoder: Decoder): Rows {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when {
        (value as? JsonArray)?.all { item -> (item as? JsonArray)?.all { item1 -> admitsColor(item1, json, true) } == true } == true -> CaseColorListList(json.decodeCase("Rows", "CaseColorListList", ListSerializer(ListSerializer(Color.serializer())), value))
        (value as? JsonArray)?.all { item -> (item as? JsonArray)?.all { item1 -> admitsString(item1, json, true) } == true } == true -> CaseStringsList(json.decodeCase("Rows", "CaseStringsList", ListSerializer(ListSerializer(String.serializer())), value))
        (value as? JsonArray)?.all { item -> (item as? JsonArray)?.all { item1 -> admitsColor(item1, json, false) } == true } == true -> CaseColorListList(json.decodeCase("Rows", "CaseColorListList", ListSerializer(ListSerializer(Color.serializer())), value))
        (value as? JsonArray)?.all { item -> (item as? JsonArray)?.all { item1 -> admitsString(item1, json, false) } == true } == true -> CaseStringsList(json.decodeCase("Rows", "CaseStringsList", ListSerializer(ListSerializer(String.serializer())), value))
        else -> throw UnionSerializationException(value, "expected a value that one of [CaseColorListList, CaseStringsList] admits")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Rows) {
      when(value) {
        is CaseColorListList -> encoder.encodeSerializableValue(ListSerializer(ListSerializer(Color.serializer())), value.value)
        is CaseStringsList -> encoder.encodeSerializableValue(ListSerializer(ListSerializer(String.serializer())), value.value)
      }
    }
  }
}

internal fun admitsRows(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (!(value is JsonArray)) return false
  return when {
    (value as? JsonArray)?.all { item -> (item as? JsonArray)?.all { item1 -> admitsColor(item1, json, exact) } == true } == true -> true
    (value as? JsonArray)?.all { item -> (item as? JsonArray)?.all { item1 -> admitsString(item1, json, exact) } == true } == true -> true
    else -> false
  }
}
