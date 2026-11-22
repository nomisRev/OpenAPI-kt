package io.github.nomisrev.render.test.client.union.decision.properties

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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = DetailedOrSimple.Serializer::class)
public sealed interface DetailedOrSimple {
  @Serializable
  @JvmInline
  public value class CaseDetailed(
    public val `value`: Detailed,
  ) : DetailedOrSimple

  @Serializable
  @JvmInline
  public value class CaseSimple(
    public val `value`: Simple,
  ) : DetailedOrSimple

  public object Serializer : KSerializer<DetailedOrSimple> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.DetailedOrSimple", PolymorphicKind.SEALED) {
      element("CaseDetailed", Detailed.serializer().descriptor)
      element("CaseSimple", Simple.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): DetailedOrSimple {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val errors = value["errors"]) {
        null, JsonNull -> when {
          admitsDetailed(value, json, true) -> CaseDetailed(json.decodeCase("DetailedOrSimple", "CaseDetailed", Detailed.serializer(), value))
          admitsSimple(value, json, true) -> CaseSimple(json.decodeCase("DetailedOrSimple", "CaseSimple", Simple.serializer(), value))
          admitsDetailed(value, json, false) -> CaseDetailed(json.decodeCase("DetailedOrSimple", "CaseDetailed", Detailed.serializer(), value))
          admitsSimple(value, json, false) -> CaseSimple(json.decodeCase("DetailedOrSimple", "CaseSimple", Simple.serializer(), value))
          else -> CaseDetailed(json.decodeCase("DetailedOrSimple", "CaseDetailed", Detailed.serializer(), value))
        }
        else -> when {
          !(errors is JsonArray) -> throw UnionSerializationException(value, "expected 'errors' to be an array")
          else -> when (val firstOfErrors = errors.firstOrNull()) {
            null -> when {
              admitsDetailed(value, json, true) -> CaseDetailed(json.decodeCase("DetailedOrSimple", "CaseDetailed", Detailed.serializer(), value))
              admitsSimple(value, json, true) -> CaseSimple(json.decodeCase("DetailedOrSimple", "CaseSimple", Simple.serializer(), value))
              admitsDetailed(value, json, false) -> CaseDetailed(json.decodeCase("DetailedOrSimple", "CaseDetailed", Detailed.serializer(), value))
              admitsSimple(value, json, false) -> CaseSimple(json.decodeCase("DetailedOrSimple", "CaseSimple", Simple.serializer(), value))
              else -> CaseDetailed(json.decodeCase("DetailedOrSimple", "CaseDetailed", Detailed.serializer(), value))
            }
            else -> when {
              firstOfErrors is JsonPrimitive && firstOfErrors.isString -> CaseSimple(json.decodeCase("DetailedOrSimple", "CaseSimple", Simple.serializer(), value))
              firstOfErrors is JsonObject -> CaseDetailed(json.decodeCase("DetailedOrSimple", "CaseDetailed", Detailed.serializer(), value))
              else -> throw UnionSerializationException(value, "expected the first element of 'errors' to be a string or an object")
            }
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: DetailedOrSimple) {
      when(value) {
        is CaseDetailed -> encoder.encodeSerializableValue(Detailed.serializer(), value.value)
        is CaseSimple -> encoder.encodeSerializableValue(Simple.serializer(), value.value)
      }
    }
  }
}
