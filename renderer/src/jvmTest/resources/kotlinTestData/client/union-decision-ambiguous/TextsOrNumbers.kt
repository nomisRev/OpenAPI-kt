package io.github.nomisrev.render.test.client.union.decision.ambiguous

import kotlin.OptIn
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = TextsOrNumbers.Serializer::class)
public sealed interface TextsOrNumbers {
  @Serializable
  @JvmInline
  public value class CaseTexts(
    public val `value`: Texts,
  ) : TextsOrNumbers

  @Serializable
  @JvmInline
  public value class CaseNumbers(
    public val `value`: Numbers,
  ) : TextsOrNumbers

  public object Serializer : KSerializer<TextsOrNumbers> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.ambiguous.TextsOrNumbers", PolymorphicKind.SEALED) {
      element("CaseTexts", Texts.serializer().descriptor)
      element("CaseNumbers", Numbers.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): TextsOrNumbers {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val first = value.values.firstOrNull()) {
        null -> CaseTexts(json.decodeCase("TextsOrNumbers", "CaseTexts", Texts.serializer(), value))
        else -> when {
          first is JsonPrimitive && first.isString -> CaseTexts(json.decodeCase("TextsOrNumbers", "CaseTexts", Texts.serializer(), value))
          first is JsonPrimitive && !first.isString && first.doubleOrNull != null -> CaseNumbers(json.decodeCase("TextsOrNumbers", "CaseNumbers", Numbers.serializer(), value))
          else -> throw UnionSerializationException(value, "expected the first value to be a string or a number")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: TextsOrNumbers) {
      when(value) {
        is CaseTexts -> encoder.encodeSerializableValue(Texts.serializer(), value.value)
        is CaseNumbers -> encoder.encodeSerializableValue(Numbers.serializer(), value.value)
      }
    }
  }
}
