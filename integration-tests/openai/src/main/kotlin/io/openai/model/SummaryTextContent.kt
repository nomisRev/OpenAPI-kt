package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * A summary text from the model.
 */
@Serializable
public data class SummaryTextContent(
  @Required
  public val type: Type = Type.SummaryText,
  public val text: String,
) {
  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("summary_text")
    SummaryText("summary_text"),
    ;
  }
}

internal fun admitsSummaryTextContent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsSummaryTextContent_Type(property, json, exact) }
  && admitsRequired(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "text" -> true; else -> false } }

internal fun admitsSummaryTextContent_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, SummaryTextContent.Type.serializer().descriptor)
