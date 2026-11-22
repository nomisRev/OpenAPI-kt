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
 * Reasoning text from the model.
 */
@Serializable
public data class ReasoningTextContent(
  @Required
  public val type: Type = Type.ReasoningText,
  public val text: String,
) {
  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("reasoning_text")
    ReasoningText("reasoning_text"),
    ;
  }
}

internal fun admitsReasoningTextContent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsReasoningTextContent_Type(property, json, exact) }
  && admitsRequired(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "text" -> true; else -> false } }

internal fun admitsReasoningTextContent_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ReasoningTextContent.Type.serializer().descriptor)
