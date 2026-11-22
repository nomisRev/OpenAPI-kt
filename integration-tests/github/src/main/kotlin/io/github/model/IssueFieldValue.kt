package io.github.model

import kotlin.Boolean
import kotlin.Double
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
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
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/**
 * A value assigned to an issue field
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class IssueFieldValue(
  @SerialName("issue_field_id")
  public val issueFieldId: Long,
  @SerialName("node_id")
  public val nodeId: String,
  @SerialName("data_type")
  public val dataType: DataType,
  public val `value`: Value?,
  @SerialName("single_select_option")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val singleSelectOption: Optional<SingleSelectOption> = Optional.Absent,
) {
  @Serializable
  public enum class DataType(
    public val `value`: String,
  ) {
    @SerialName("text")
    Text("text"),
    @SerialName("single_select")
    SingleSelect("single_select"),
    @SerialName("number")
    Number("number"),
    @SerialName("date")
    Date("date"),
    ;
  }

  /**
   * Details about the selected option (only present for single_select fields)
   */
  @Serializable
  public data class SingleSelectOption(
    public val id: Long,
    public val name: String,
    public val color: String,
  )

  /**
   * The value of the issue field
   */
  @Serializable(with = Value.Serializer::class)
  public sealed interface Value {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : Value

    @Serializable
    @JvmInline
    public value class CaseDouble(
      public val `value`: Double,
    ) : Value

    @Serializable
    @JvmInline
    public value class CaseLong(
      public val `value`: Long,
    ) : Value

    public object Serializer : KSerializer<Value> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.model.IssueFieldValue.Value", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseDouble", Double.serializer().descriptor)
        element("CaseLong", Long.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Value {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("IssueFieldValue.Value", "CaseString", String.serializer(), value))
          value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> when {
            value.longOrNull != null -> CaseLong(json.decodeCase("IssueFieldValue.Value", "CaseLong", Long.serializer(), value))
            else -> CaseDouble(json.decodeCase("IssueFieldValue.Value", "CaseDouble", Double.serializer(), value))
          }
          else -> throw UnionSerializationException(value, "expected a string or a number")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Value) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
          is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
        }
      }
    }
  }
}

internal fun admitsIssueFieldValue(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["issue_field_id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["data_type"]) { property -> admitsIssueFieldValue_DataType(property, json, exact) }
  && admitsNullable(value["value"], json, exact) { property -> admitsIssueFieldValue_Value(property, json, exact) }
  && admitsOptional(value["single_select_option"]) { property -> admitsIssueFieldValue_SingleSelectOption(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "issue_field_id", "node_id", "data_type", "value", "single_select_option" -> true; else -> false } }

internal fun admitsIssueFieldValue_DataType(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, IssueFieldValue.DataType.serializer().descriptor)

internal fun admitsIssueFieldValue_SingleSelectOption(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["color"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "name", "color" -> true; else -> false } }

internal fun admitsIssueFieldValue_Value(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> when {
    value.longOrNull != null -> admitsLong(value, exact)
    else -> admitsDouble(value, json, exact)
  }
  else -> false
}
