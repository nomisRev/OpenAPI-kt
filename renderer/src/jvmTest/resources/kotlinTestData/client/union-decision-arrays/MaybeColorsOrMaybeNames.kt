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
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = MaybeColorsOrMaybeNames.Serializer::class)
public sealed interface MaybeColorsOrMaybeNames {
  @Serializable
  @JvmInline
  public value class CaseColorList(
    public val `value`: List<Color?>,
  ) : MaybeColorsOrMaybeNames

  @Serializable
  @JvmInline
  public value class CaseStrings(
    public val `value`: List<String?>,
  ) : MaybeColorsOrMaybeNames

  public object Serializer : KSerializer<MaybeColorsOrMaybeNames> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.MaybeColorsOrMaybeNames", PolymorphicKind.SEALED) {
      element("CaseColorList", ListSerializer(Color.serializer().nullable).descriptor)
      element("CaseStrings", ListSerializer(String.serializer().nullable).descriptor)
    }

    override fun deserialize(decoder: Decoder): MaybeColorsOrMaybeNames {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull { it !is JsonNull }) {
        null -> CaseColorList(json.decodeCase("MaybeColorsOrMaybeNames", "CaseColorList", ListSerializer(Color.serializer().nullable), value))
        else -> when {
          first is JsonPrimitive && first.isString -> when {
            value.all { it is JsonNull || it is JsonPrimitive && it.isString && it.content in setOf("red", "green") } -> CaseColorList(json.decodeCase("MaybeColorsOrMaybeNames", "CaseColorList", ListSerializer(Color.serializer().nullable), value))
            else -> CaseStrings(json.decodeCase("MaybeColorsOrMaybeNames", "CaseStrings", ListSerializer(String.serializer().nullable), value))
          }
          else -> throw UnionSerializationException(value, "expected the first element that is not null to be a string")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: MaybeColorsOrMaybeNames) {
      when(value) {
        is CaseColorList -> encoder.encodeSerializableValue(ListSerializer(Color.serializer().nullable), value.value)
        is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer().nullable), value.value)
      }
    }
  }
}
