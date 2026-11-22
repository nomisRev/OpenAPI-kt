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
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = ColorsOrNames.Serializer::class)
public sealed interface ColorsOrNames {
  @Serializable
  @JvmInline
  public value class CaseColorList(
    public val `value`: List<Color>,
  ) : ColorsOrNames

  @Serializable
  @JvmInline
  public value class CaseStrings(
    public val `value`: List<String>,
  ) : ColorsOrNames

  public object Serializer : KSerializer<ColorsOrNames> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.ColorsOrNames", PolymorphicKind.SEALED) {
      element("CaseColorList", ListSerializer(Color.serializer()).descriptor)
      element("CaseStrings", ListSerializer(String.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): ColorsOrNames {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CaseColorList(json.decodeCase("ColorsOrNames", "CaseColorList", ListSerializer(Color.serializer()), value))
        else -> when {
          !(first is JsonPrimitive && first.isString) -> throw UnionSerializationException(value, "expected the first element to be a string")
          else -> when {
            value.all { it is JsonPrimitive && it.isString && it.content in setOf("red", "green") } -> CaseColorList(json.decodeCase("ColorsOrNames", "CaseColorList", ListSerializer(Color.serializer()), value))
            else -> CaseStrings(json.decodeCase("ColorsOrNames", "CaseStrings", ListSerializer(String.serializer()), value))
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: ColorsOrNames) {
      when(value) {
        is CaseColorList -> encoder.encodeSerializableValue(ListSerializer(Color.serializer()), value.value)
        is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
      }
    }
  }
}
