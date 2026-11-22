package io.openai.model

import kotlin.Boolean
import kotlin.Double
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Represents a transcription response returned by model, based on the provided input.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class CreateTranscriptionResponseJson(
  public val text: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val logprobs: List<Logprobs>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val usage: Usage? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Logprobs(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val token: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val logprob: Double? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val bytes: List<Double>? = null,
  )

  /**
   * Token usage statistics for the request.
   */
  @OptIn(ExperimentalSerializationApi::class)
  @JsonClassDiscriminator("type")
  @Serializable
  public sealed interface Usage {
    /**
     * Usage statistics for models billed by token usage.
     */
    @SerialName("tokens")
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Tokens(
      @SerialName("input_tokens")
      public val inputTokens: Long,
      @SerialName("input_token_details")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val inputTokenDetails: InputTokenDetails? = null,
      @SerialName("output_tokens")
      public val outputTokens: Long,
      @SerialName("total_tokens")
      public val totalTokens: Long,
    ) : Usage {
      /**
       * Details about the input tokens billed for this request.
       */
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class InputTokenDetails(
        @SerialName("text_tokens")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val textTokens: Long? = null,
        @SerialName("audio_tokens")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val audioTokens: Long? = null,
      )
    }

    /**
     * Usage statistics for models billed by audio input duration.
     */
    @SerialName("duration")
    @Serializable
    public data class Duration(
      public val seconds: Double,
    ) : Usage
  }
}

internal fun admitsCreateTranscriptionResponseJson(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["logprobs"]) { property -> (property as? JsonArray)?.all { item -> admitsCreateTranscriptionResponseJson_Logprobs(item, json, exact) } == true }
  && admitsOptional(value["usage"]) { property -> admitsCreateTranscriptionResponseJson_Usage(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "text", "logprobs", "usage" -> true; else -> false } }

internal fun admitsCreateTranscriptionResponseJson_Logprobs(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["token"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["logprob"]) { property -> admitsDouble(property, json, exact) }
  && admitsOptional(value["bytes"]) { property -> (property as? JsonArray)?.all { item -> admitsDouble(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "token", "logprob", "bytes" -> true; else -> false } }

internal fun admitsCreateTranscriptionResponseJson_Usage(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "tokens" -> admitsCreateTranscriptionResponseJson_Usage_Tokens(body, json, exact)
    "duration" -> admitsCreateTranscriptionResponseJson_Usage_Duration(body, json, exact)
    else -> false
  }
}

internal fun admitsCreateTranscriptionResponseJson_Usage_Tokens(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["input_tokens"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["input_token_details"]) { property -> admitsCreateTranscriptionResponseJson_Usage_Tokens_InputTokenDetails(property, json, exact) }
  && admitsRequired(value["output_tokens"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["total_tokens"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "input_tokens", "input_token_details", "output_tokens", "total_tokens" -> true; else -> false } }

internal fun admitsCreateTranscriptionResponseJson_Usage_Tokens_InputTokenDetails(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["text_tokens"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["audio_tokens"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "text_tokens", "audio_tokens" -> true; else -> false } }

internal fun admitsCreateTranscriptionResponseJson_Usage_Duration(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["seconds"]) { property -> admitsDouble(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "seconds" }
