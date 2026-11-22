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

@Serializable(with = Reading.Serializer::class)
public sealed interface Reading {
  @Serializable
  @JvmInline
  public value class CaseText(
    public val `value`: Text,
  ) : Reading

  @Serializable
  @JvmInline
  public value class CaseCount(
    public val `value`: Count,
  ) : Reading

  public object Serializer : KSerializer<Reading> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.asked.Reading", PolymorphicKind.SEALED) {
      element("CaseText", Text.serializer().descriptor)
      element("CaseCount", Count.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Reading {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when {
        admitsText(value, json, true) -> CaseText(json.decodeCase("Reading", "CaseText", Text.serializer(), value))
        admitsCount(value, json, true) -> CaseCount(json.decodeCase("Reading", "CaseCount", Count.serializer(), value))
        admitsText(value, json, false) -> CaseText(json.decodeCase("Reading", "CaseText", Text.serializer(), value))
        admitsCount(value, json, false) -> CaseCount(json.decodeCase("Reading", "CaseCount", Count.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a value that one of [CaseText, CaseCount] admits")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Reading) {
      when(value) {
        is CaseText -> encoder.encodeSerializableValue(Text.serializer(), value.value)
        is CaseCount -> encoder.encodeSerializableValue(Count.serializer(), value.value)
      }
    }
  }
}

internal fun admitsReading(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (value !is JsonObject) return false
  return when {
    admitsText(value, json, exact) -> true
    admitsCount(value, json, exact) -> true
    else -> false
  }
}
