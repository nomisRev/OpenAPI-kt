package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Long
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
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = TextRowsOrCountRows.Serializer::class)
public sealed interface TextRowsOrCountRows {
  @Serializable
  @JvmInline
  public value class CaseStringsList(
    public val `value`: List<List<String>>,
  ) : TextRowsOrCountRows

  @Serializable
  @JvmInline
  public value class CaseLongsList(
    public val `value`: List<List<Long>>,
  ) : TextRowsOrCountRows

  public object Serializer : KSerializer<TextRowsOrCountRows> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.TextRowsOrCountRows", PolymorphicKind.SEALED) {
      element("CaseStringsList", ListSerializer(ListSerializer(String.serializer())).descriptor)
      element("CaseLongsList", ListSerializer(ListSerializer(Long.serializer())).descriptor)
    }

    override fun deserialize(decoder: Decoder): TextRowsOrCountRows {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull { !(it is JsonArray && it.isEmpty()) }) {
        null -> CaseStringsList(json.decodeCase("TextRowsOrCountRows", "CaseStringsList", ListSerializer(ListSerializer(String.serializer())), value))
        else -> when {
          !(first is JsonArray) -> throw UnionSerializationException(value, "expected the first element that is not empty to be an array")
          else -> when (val firstOfFirst = first.firstOrNull()) {
            null -> CaseStringsList(json.decodeCase("TextRowsOrCountRows", "CaseStringsList", ListSerializer(ListSerializer(String.serializer())), value))
            else -> when {
              firstOfFirst is JsonPrimitive && firstOfFirst.isString -> CaseStringsList(json.decodeCase("TextRowsOrCountRows", "CaseStringsList", ListSerializer(ListSerializer(String.serializer())), value))
              firstOfFirst is JsonPrimitive && !firstOfFirst.isString && firstOfFirst.doubleOrNull != null -> CaseLongsList(json.decodeCase("TextRowsOrCountRows", "CaseLongsList", ListSerializer(ListSerializer(Long.serializer())), value))
              else -> throw UnionSerializationException(value, "expected the first element of the first element that is not empty to be a string or a number")
            }
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: TextRowsOrCountRows) {
      when(value) {
        is CaseStringsList -> encoder.encodeSerializableValue(ListSerializer(ListSerializer(String.serializer())), value.value)
        is CaseLongsList -> encoder.encodeSerializableValue(ListSerializer(ListSerializer(Long.serializer())), value.value)
      }
    }
  }
}
