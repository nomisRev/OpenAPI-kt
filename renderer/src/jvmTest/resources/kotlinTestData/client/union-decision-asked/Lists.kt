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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement

@Serializable(with = Lists.Serializer::class)
public sealed interface Lists {
  @Serializable
  @JvmInline
  public value class CaseColors(
    public val `value`: Colors,
  ) : Lists

  @Serializable
  @JvmInline
  public value class CaseNames(
    public val `value`: Names,
  ) : Lists

  public object Serializer : KSerializer<Lists> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.asked.Lists", PolymorphicKind.SEALED) {
      element("CaseColors", Colors.serializer().descriptor)
      element("CaseNames", Names.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Lists {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when {
        admitsColors(value, json, true) -> CaseColors(json.decodeCase("Lists", "CaseColors", Colors.serializer(), value))
        admitsNames(value, json, true) -> CaseNames(json.decodeCase("Lists", "CaseNames", Names.serializer(), value))
        admitsColors(value, json, false) -> CaseColors(json.decodeCase("Lists", "CaseColors", Colors.serializer(), value))
        admitsNames(value, json, false) -> CaseNames(json.decodeCase("Lists", "CaseNames", Names.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a value that one of [CaseColors, CaseNames] admits")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Lists) {
      when(value) {
        is CaseColors -> encoder.encodeSerializableValue(Colors.serializer(), value.value)
        is CaseNames -> encoder.encodeSerializableValue(Names.serializer(), value.value)
      }
    }
  }
}

internal fun admitsLists(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (!(value is JsonArray)) return false
  return when {
    admitsColors(value, json, exact) -> true
    admitsNames(value, json, exact) -> true
    else -> false
  }
}
