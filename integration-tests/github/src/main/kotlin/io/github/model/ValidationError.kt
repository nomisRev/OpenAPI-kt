package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/**
 * Validation Error
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class ValidationError(
  public val message: String,
  @SerialName("documentation_url")
  public val documentationUrl: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val errors: List<Errors>? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Errors(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val resource: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val `field`: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val message: String? = null,
    public val code: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val index: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val `value`: Optional<Value> = Optional.Absent,
  ) {
    @Serializable(with = Value.Serializer::class)
    public sealed interface Value {
      @Serializable
      @JvmInline
      public value class CaseString(
        public val `value`: String,
      ) : Value

      @Serializable
      @JvmInline
      public value class CaseLong(
        public val `value`: Long,
      ) : Value

      @Serializable
      @JvmInline
      public value class CaseStrings(
        public val `value`: List<String>,
      ) : Value

      public object Serializer : KSerializer<Value> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.github.model.ValidationError.Errors.Value", PolymorphicKind.SEALED) {
          element("CaseString", String.serializer().descriptor)
          element("CaseLong", Long.serializer().descriptor)
          element("CaseStrings", ListSerializer(String.serializer()).descriptor)
        }

        override fun deserialize(decoder: Decoder): Value {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("ValidationError.Errors.Value", "CaseString", String.serializer(), value))
            value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("ValidationError.Errors.Value", "CaseLong", Long.serializer(), value))
            value is JsonArray -> CaseStrings(json.decodeCase("ValidationError.Errors.Value", "CaseStrings", ListSerializer(String.serializer()), value))
            else -> throw UnionSerializationException(value, "expected a string, a number or an array")
          }
        }

        override fun serialize(encoder: Encoder, `value`: Value) {
          when(value) {
            is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
            is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
            is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
          }
        }
      }
    }
  }
}

internal fun admitsValidationError(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["message"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["documentation_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["errors"]) { property -> (property as? JsonArray)?.all { item -> admitsValidationError_Errors(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "message", "documentation_url", "errors" -> true; else -> false } }

internal fun admitsValidationError_Errors(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["resource"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["field"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["message"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["code"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["index"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["value"]) { property -> admitsValidationError_Errors_Value(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "resource", "field", "message", "code", "index", "value" -> true; else -> false } }

internal fun admitsValidationError_Errors_Value(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> admitsLong(value, exact)
  value is JsonArray -> (value as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true
  else -> false
}
