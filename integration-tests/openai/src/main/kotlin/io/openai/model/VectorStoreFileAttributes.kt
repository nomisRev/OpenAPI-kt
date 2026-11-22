package io.openai.model

import kotlin.Boolean
import kotlin.Double
import kotlin.OptIn
import kotlin.String
import kotlin.collections.Map
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * Set of 16 key-value pairs that can be attached to an object. This can be
 * useful for storing additional information about the object in a structured
 * format, and querying for objects via API or the dashboard. Keys are strings
 * with a maximum length of 64 characters. Values are strings with a maximum
 * length of 512 characters, booleans, or numbers.
 *
 */
@JvmInline
@Serializable
public value class VectorStoreFileAttributes(
  public val values: Map<String, AdditionalProperties>,
) {
  @Serializable(with = AdditionalProperties.Serializer::class)
  public sealed interface AdditionalProperties {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : AdditionalProperties

    @Serializable
    @JvmInline
    public value class CaseDouble(
      public val `value`: Double,
    ) : AdditionalProperties

    @Serializable
    @JvmInline
    public value class CaseBoolean(
      public val `value`: Boolean,
    ) : AdditionalProperties

    public object Serializer : KSerializer<AdditionalProperties> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.openai.model.VectorStoreFileAttributes.AdditionalProperties", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseDouble", Double.serializer().descriptor)
        element("CaseBoolean", Boolean.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): AdditionalProperties {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("VectorStoreFileAttributes.AdditionalProperties", "CaseString", String.serializer(), value))
          value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseDouble(json.decodeCase("VectorStoreFileAttributes.AdditionalProperties", "CaseDouble", Double.serializer(), value))
          value is JsonPrimitive && !value.isString && value.booleanOrNull != null -> CaseBoolean(json.decodeCase("VectorStoreFileAttributes.AdditionalProperties", "CaseBoolean", Boolean.serializer(), value))
          else -> throw UnionSerializationException(value, "expected a string, a number or a boolean")
        }
      }

      override fun serialize(encoder: Encoder, `value`: AdditionalProperties) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
          is CaseBoolean -> encoder.encodeSerializableValue(Boolean.serializer(), value.value)
        }
      }
    }
  }
}

internal fun admitsVectorStoreFileAttributes(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = (value as? JsonObject)?.values?.all { item -> admitsVectorStoreFileAttributes_AdditionalProperties(item, json, exact) } == true

internal fun admitsVectorStoreFileAttributes_AdditionalProperties(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> admitsDouble(value, json, exact)
  value is JsonPrimitive && !value.isString && value.booleanOrNull != null -> admitsBoolean(value, exact)
  else -> false
}
