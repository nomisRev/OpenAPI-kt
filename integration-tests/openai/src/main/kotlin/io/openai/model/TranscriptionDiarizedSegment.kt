package io.openai.model

import kotlin.Boolean
import kotlin.Float
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * A segment of diarized transcript text with speaker metadata.
 */
@Serializable
public data class TranscriptionDiarizedSegment(
  public val type: Type,
  public val id: String,
  public val start: Float,
  public val end: Float,
  public val text: String,
  public val speaker: String,
) {
  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("transcript.text.segment")
    TranscriptTextSegment("transcript.text.segment"),
    ;
  }
}

internal fun admitsTranscriptionDiarizedSegment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTranscriptionDiarizedSegment_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["start"]) { property -> admitsFloat(property, json, exact) }
  && admitsRequired(value["end"]) { property -> admitsFloat(property, json, exact) }
  && admitsRequired(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["speaker"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "start", "end", "text", "speaker" -> true; else -> false } }

internal fun admitsTranscriptionDiarizedSegment_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, TranscriptionDiarizedSegment.Type.serializer().descriptor)
