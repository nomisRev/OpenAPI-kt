package io.openai.model

import kotlin.Boolean
import kotlin.Double
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Usage statistics for models billed by audio input duration.
 */
@Serializable
public data class TranscriptTextUsageDuration(
  public val type: Type,
  public val seconds: Double,
) {
  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("duration")
    Duration("duration"),
    ;
  }
}

internal fun admitsTranscriptTextUsageDuration(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTranscriptTextUsageDuration_Type(property, json, exact) }
  && admitsRequired(value["seconds"]) { property -> admitsDouble(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "seconds" -> true; else -> false } }

internal fun admitsTranscriptTextUsageDuration_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, TranscriptTextUsageDuration.Type.serializer().descriptor)
