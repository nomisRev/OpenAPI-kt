package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable(with = Chain.Serializer::class)
public sealed interface Chain {
  @Serializable
  @JvmInline
  public value class CaseWords(
    public val `value`: Words,
  ) : Chain

  @Serializable
  @JvmInline
  public value class CaseDigits(
    public val `value`: Digits,
  ) : Chain

  public object Serializer : KSerializer<Chain> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.asked.Chain", PolymorphicKind.SEALED) {
      element("CaseWords", Words.serializer().descriptor)
      element("CaseDigits", Digits.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Chain {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "word" in value -> when {
          admitsWords(value, json, true) -> CaseWords(json.decodeCase("Chain", "CaseWords", Words.serializer(), value))
          admitsDigits(value, json, true) -> CaseDigits(json.decodeCase("Chain", "CaseDigits", Digits.serializer(), value))
          admitsWords(value, json, false) -> CaseWords(json.decodeCase("Chain", "CaseWords", Words.serializer(), value))
          admitsDigits(value, json, false) -> CaseDigits(json.decodeCase("Chain", "CaseDigits", Digits.serializer(), value))
          else -> CaseWords(json.decodeCase("Chain", "CaseWords", Words.serializer(), value))
        }
        "digit" in value -> when {
          admitsDigits(value, json, true) -> CaseDigits(json.decodeCase("Chain", "CaseDigits", Digits.serializer(), value))
          admitsWords(value, json, true) -> CaseWords(json.decodeCase("Chain", "CaseWords", Words.serializer(), value))
          admitsDigits(value, json, false) -> CaseDigits(json.decodeCase("Chain", "CaseDigits", Digits.serializer(), value))
          admitsWords(value, json, false) -> CaseWords(json.decodeCase("Chain", "CaseWords", Words.serializer(), value))
          else -> CaseDigits(json.decodeCase("Chain", "CaseDigits", Digits.serializer(), value))
        }
        else -> when {
          admitsWords(value, json, true) -> CaseWords(json.decodeCase("Chain", "CaseWords", Words.serializer(), value))
          admitsDigits(value, json, true) -> CaseDigits(json.decodeCase("Chain", "CaseDigits", Digits.serializer(), value))
          admitsWords(value, json, false) -> CaseWords(json.decodeCase("Chain", "CaseWords", Words.serializer(), value))
          admitsDigits(value, json, false) -> CaseDigits(json.decodeCase("Chain", "CaseDigits", Digits.serializer(), value))
          else -> CaseWords(json.decodeCase("Chain", "CaseWords", Words.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Chain) {
      when(value) {
        is CaseWords -> encoder.encodeSerializableValue(Words.serializer(), value.value)
        is CaseDigits -> encoder.encodeSerializableValue(Digits.serializer(), value.value)
      }
    }
  }
}

internal fun admitsChain(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value !is JsonObject -> false
  "word" in value -> when {
    admitsWords(value, json, exact) -> true
    admitsDigits(value, json, exact) -> true
    else -> false
  }
  "digit" in value -> when {
    admitsDigits(value, json, exact) -> true
    admitsWords(value, json, exact) -> true
    else -> false
  }
  else -> when {
    admitsWords(value, json, exact) -> true
    admitsDigits(value, json, exact) -> true
    else -> false
  }
}
