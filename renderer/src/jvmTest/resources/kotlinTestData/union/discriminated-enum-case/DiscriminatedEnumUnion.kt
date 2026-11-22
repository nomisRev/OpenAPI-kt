package io.github.nomisrev.render.test.union.discriminated.`enum`.case

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = DiscriminatedEnumUnion.Serializer::class)
public sealed interface DiscriminatedEnumUnion {
  @Serializable
  public enum class AscOrDesc(
    public val `value`: String,
  ) : DiscriminatedEnumUnion {
    @SerialName("asc")
    Asc("asc"),
    @SerialName("desc")
    Desc("desc"),
    ;
  }

  @Serializable
  public data class Manual(
    public val kind: String,
  ) : DiscriminatedEnumUnion

  public object Serializer : KSerializer<DiscriminatedEnumUnion> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.union.discriminated.enum.case.DiscriminatedEnumUnion", PolymorphicKind.SEALED) {
      element("AscOrDesc", AscOrDesc.serializer().descriptor)
      element("Manual", Manual.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): DiscriminatedEnumUnion {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!((value is JsonPrimitive && value.isString) || value is JsonObject)) throw UnionSerializationException(value, "expected a string or an object")
      return when {
        value !is JsonObject -> json.decodeCase("DiscriminatedEnumUnion", "AscOrDesc", AscOrDesc.serializer(), value)
        else -> when ((value["kind"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
          "manual" -> json.decodeCase("DiscriminatedEnumUnion", "Manual", Manual.serializer(), value)
          else -> when {
            "kind" !in value || admitsDiscriminatedEnumUnion_AscOrDesc(value, json, false) -> json.decodeCase("DiscriminatedEnumUnion", "AscOrDesc", AscOrDesc.serializer(), value)
            else -> throw UnionSerializationException(value, "expected 'kind' to be one of [manual]")
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: DiscriminatedEnumUnion) {
      when(value) {
        is AscOrDesc -> encoder.encodeSerializableValue(AscOrDesc.serializer(), value)
        is Manual -> encoder.encodeSerializableValue(Manual.serializer(), value)
      }
    }
  }
}

internal fun admitsDiscriminatedEnumUnion_AscOrDesc(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, DiscriminatedEnumUnion.AscOrDesc.serializer().descriptor)

internal fun admitsDiscriminatedEnumUnion_Manual(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["kind"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "kind" }
