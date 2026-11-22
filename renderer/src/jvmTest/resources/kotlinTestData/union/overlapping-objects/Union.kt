package io.github.nomisrev.render.test.union.overlapping.objects

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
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

@Serializable(with = Union.Serializer::class)
public sealed interface Union {
  @Serializable
  public data class AAndB(
    public val a: String,
    public val b: String,
  ) : Union

  @Serializable
  public data class AAndBAndC(
    public val a: String,
    public val b: String,
    public val c: String,
  ) : Union

  public object Serializer : KSerializer<Union> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.union.overlapping.objects.Union", PolymorphicKind.SEALED) {
      element("AAndB", AAndB.serializer().descriptor)
      element("AAndBAndC", AAndBAndC.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Union {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "c" in value -> when {
          admitsUnion_AAndBAndC(value, json, true) -> json.decodeCase("Union", "AAndBAndC", AAndBAndC.serializer(), value)
          admitsUnion_AAndB(value, json, true) -> json.decodeCase("Union", "AAndB", AAndB.serializer(), value)
          admitsUnion_AAndBAndC(value, json, false) -> json.decodeCase("Union", "AAndBAndC", AAndBAndC.serializer(), value)
          admitsUnion_AAndB(value, json, false) -> json.decodeCase("Union", "AAndB", AAndB.serializer(), value)
          else -> json.decodeCase("Union", "AAndBAndC", AAndBAndC.serializer(), value)
        }
        else -> when {
          admitsUnion_AAndB(value, json, true) -> json.decodeCase("Union", "AAndB", AAndB.serializer(), value)
          admitsUnion_AAndBAndC(value, json, true) -> json.decodeCase("Union", "AAndBAndC", AAndBAndC.serializer(), value)
          admitsUnion_AAndB(value, json, false) -> json.decodeCase("Union", "AAndB", AAndB.serializer(), value)
          admitsUnion_AAndBAndC(value, json, false) -> json.decodeCase("Union", "AAndBAndC", AAndBAndC.serializer(), value)
          else -> json.decodeCase("Union", "AAndB", AAndB.serializer(), value)
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Union) {
      when(value) {
        is AAndB -> encoder.encodeSerializableValue(AAndB.serializer(), value)
        is AAndBAndC -> encoder.encodeSerializableValue(AAndBAndC.serializer(), value)
      }
    }
  }
}

internal fun admitsUnion_AAndB(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["a"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["b"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "a", "b" -> true; else -> false } }

internal fun admitsUnion_AAndBAndC(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["a"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["b"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["c"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "a", "b", "c" -> true; else -> false } }
