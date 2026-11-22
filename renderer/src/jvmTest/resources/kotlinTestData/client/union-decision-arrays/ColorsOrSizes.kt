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
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = ColorsOrSizes.Serializer::class)
public sealed interface ColorsOrSizes {
  @Serializable
  @JvmInline
  public value class CaseColorList(
    public val `value`: List<Color>,
  ) : ColorsOrSizes

  @Serializable
  @JvmInline
  public value class CaseSizeList(
    public val `value`: List<Size>,
  ) : ColorsOrSizes

  public object Serializer : KSerializer<ColorsOrSizes> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.ColorsOrSizes", PolymorphicKind.SEALED) {
      element("CaseColorList", ListSerializer(Color.serializer()).descriptor)
      element("CaseSizeList", ListSerializer(Size.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): ColorsOrSizes {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CaseColorList(json.decodeCase("ColorsOrSizes", "CaseColorList", ListSerializer(Color.serializer()), value))
        else -> when {
          !(first is JsonPrimitive && first.isString) -> throw UnionSerializationException(value, "expected the first element to be a string")
          else -> when (first.content) {
            "red", "green" -> CaseColorList(json.decodeCase("ColorsOrSizes", "CaseColorList", ListSerializer(Color.serializer()), value))
            "small", "large" -> CaseSizeList(json.decodeCase("ColorsOrSizes", "CaseSizeList", ListSerializer(Size.serializer()), value))
            else -> throw UnionSerializationException(value, "expected the first element to be one of [red, green, small, large]")
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: ColorsOrSizes) {
      when(value) {
        is CaseColorList -> encoder.encodeSerializableValue(ListSerializer(Color.serializer()), value.value)
        is CaseSizeList -> encoder.encodeSerializableValue(ListSerializer(Size.serializer()), value.value)
      }
    }
  }
}
