package io.github.nomisrev.render.test.client.union.decision.free.form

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

@Serializable(with = Names.Serializer::class)
public sealed interface Names {
  @Serializable
  @JvmInline
  public value class CaseStrings(
    public val `value`: List<String>,
  ) : Names

  @Serializable
  @JvmInline
  public value class CaseJsonElements(
    public val `value`: JsonArray,
  ) : Names

  public object Serializer : KSerializer<Names> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.free.form.Names", PolymorphicKind.SEALED) {
      element("CaseStrings", ListSerializer(String.serializer()).descriptor)
      element("CaseJsonElements", JsonArray.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Names {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when {
        (value as? JsonArray)?.all { item -> admitsString(item, json, false) } == true -> CaseStrings(json.decodeCase("Names", "CaseStrings", ListSerializer(String.serializer()), value))
        else -> CaseJsonElements(json.decodeCase("Names", "CaseJsonElements", JsonArray.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: Names) {
      when(value) {
        is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
        is CaseJsonElements -> encoder.encodeSerializableValue(JsonArray.serializer(), value.value)
      }
    }
  }
}

internal fun admitsNames(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (!(value is JsonArray)) return false
  return when {
    (value as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true -> true
    else -> value is JsonArray
  }
}
