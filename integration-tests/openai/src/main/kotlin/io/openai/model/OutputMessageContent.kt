package io.openai.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@JsonClassDiscriminator("type")
@Serializable
public sealed interface OutputMessageContent {
  /**
   * A text output from the model.
   */
  @SerialName("output_text")
  @Serializable
  public data class OutputText(
    public val text: String,
    public val annotations: List<Annotation>,
    public val logprobs: List<LogProb>,
  ) : OutputMessageContent

  /**
   * A refusal from the model.
   */
  @SerialName("refusal")
  @Serializable
  public data class Refusal(
    public val refusal: String,
  ) : OutputMessageContent
}

internal fun admitsOutputMessageContent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "output_text" -> admitsOutputMessageContent_OutputText(body, json, exact)
    "refusal" -> admitsOutputMessageContent_Refusal(body, json, exact)
    else -> false
  }
}

internal fun admitsOutputMessageContent_OutputText(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["annotations"]) { property -> (property as? JsonArray)?.all { item -> admitsAnnotation(item, json, exact) } == true }
  && admitsRequired(value["logprobs"]) { property -> (property as? JsonArray)?.all { item -> admitsLogProb(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "text", "annotations", "logprobs" -> true; else -> false } }

internal fun admitsOutputMessageContent_Refusal(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["refusal"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "refusal" }
