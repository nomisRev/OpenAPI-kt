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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Trouble.Serializer::class)
public sealed interface Trouble {
  @Serializable
  @JvmInline
  public value class CaseDetailed(
    public val `value`: Detailed,
  ) : Trouble

  @Serializable
  @JvmInline
  public value class CaseSimple(
    public val `value`: Simple,
  ) : Trouble

  public object Serializer : KSerializer<Trouble> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.asked.Trouble", PolymorphicKind.SEALED) {
      element("CaseDetailed", Detailed.serializer().descriptor)
      element("CaseSimple", Simple.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Trouble {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val errors = value["errors"]) {
        null -> throw UnionSerializationException(value, "expected the key 'errors'")
        else -> when {
          !(errors is JsonArray) -> throw UnionSerializationException(value, "expected 'errors' to be an array")
          else -> when (val firstOfErrors = errors.firstOrNull()) {
            null -> when {
              admitsDetailed(value, json, true) -> CaseDetailed(json.decodeCase("Trouble", "CaseDetailed", Detailed.serializer(), value))
              admitsSimple(value, json, true) -> CaseSimple(json.decodeCase("Trouble", "CaseSimple", Simple.serializer(), value))
              admitsDetailed(value, json, false) -> CaseDetailed(json.decodeCase("Trouble", "CaseDetailed", Detailed.serializer(), value))
              admitsSimple(value, json, false) -> CaseSimple(json.decodeCase("Trouble", "CaseSimple", Simple.serializer(), value))
              else -> CaseDetailed(json.decodeCase("Trouble", "CaseDetailed", Detailed.serializer(), value))
            }
            else -> when {
              firstOfErrors is JsonPrimitive && firstOfErrors.isString -> CaseSimple(json.decodeCase("Trouble", "CaseSimple", Simple.serializer(), value))
              firstOfErrors is JsonObject -> CaseDetailed(json.decodeCase("Trouble", "CaseDetailed", Detailed.serializer(), value))
              else -> throw UnionSerializationException(value, "expected the first element of 'errors' to be a string or an object")
            }
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Trouble) {
      when(value) {
        is CaseDetailed -> encoder.encodeSerializableValue(Detailed.serializer(), value.value)
        is CaseSimple -> encoder.encodeSerializableValue(Simple.serializer(), value.value)
      }
    }
  }
}

internal fun admitsTrouble(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (value !is JsonObject) return false
  return when (val errors = value["errors"]) {
    null -> false
    else -> when {
      !(errors is JsonArray) -> false
      else -> when (val firstOfErrors = errors.firstOrNull()) {
        null -> when {
          admitsDetailed(value, json, exact) -> true
          admitsSimple(value, json, exact) -> true
          else -> false
        }
        else -> when {
          firstOfErrors is JsonPrimitive && firstOfErrors.isString -> admitsSimple(value, json, exact)
          firstOfErrors is JsonObject -> admitsDetailed(value, json, exact)
          else -> false
        }
      }
    }
  }
}
