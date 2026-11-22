package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * An audio input to the model.
 *
 */
@Serializable
public data class InputAudio(
  public val type: Type,
  @SerialName("input_audio")
  public val inputAudio: InputAudio,
) {
  @Serializable
  public data class InputAudio(
    public val `data`: String,
    public val format: Format,
  ) {
    @Serializable
    public enum class Format(
      public val `value`: String,
    ) {
      @SerialName("mp3")
      Mp3("mp3"),
      @SerialName("wav")
      Wav("wav"),
      ;
    }
  }

  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("input_audio")
    InputAudio("input_audio"),
    ;
  }
}

internal fun admitsInputAudio(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsInputAudio_Type(property, json, exact) }
  && admitsRequired(value["input_audio"]) { property -> admitsInputAudio_InputAudio(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "input_audio" -> true; else -> false } }

internal fun admitsInputAudio_InputAudio(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["data"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["format"]) { property -> admitsInputAudio_InputAudio_Format(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "data", "format" -> true; else -> false } }

internal fun admitsInputAudio_InputAudio_Format(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, InputAudio.InputAudio.Format.serializer().descriptor)

internal fun admitsInputAudio_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, InputAudio.Type.serializer().descriptor)
