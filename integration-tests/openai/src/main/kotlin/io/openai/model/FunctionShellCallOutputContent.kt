package io.openai.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * The content of a shell tool call output that was emitted.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class FunctionShellCallOutputContent(
  public val stdout: String,
  public val stderr: String,
  public val outcome: Outcome,
  @SerialName("created_by")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val createdBy: String? = null,
) {
  /**
   * Represents either an exit outcome (with an exit code) or a timeout outcome for a shell call output chunk.
   */
  @OptIn(ExperimentalSerializationApi::class)
  @JsonClassDiscriminator("type")
  @Serializable
  public sealed interface Outcome {
    @Serializable
    @SerialName("timeout")
    public data object Timeout : Outcome

    /**
     * Indicates that the shell commands finished and returned an exit code.
     */
    @SerialName("exit")
    @Serializable
    public data class Exit(
      @SerialName("exit_code")
      public val exitCode: Long,
    ) : Outcome
  }
}

internal fun admitsFunctionShellCallOutputContent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["stdout"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["stderr"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["outcome"]) { property -> admitsFunctionShellCallOutputContent_Outcome(property, json, exact) }
  && admitsOptional(value["created_by"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "stdout", "stderr", "outcome", "created_by" -> true; else -> false } }

internal fun admitsFunctionShellCallOutputContent_Outcome(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "timeout" -> admitsUnit(body, json)
    "exit" -> admitsFunctionShellCallOutputContent_Outcome_Exit(body, json, exact)
    else -> false
  }
}

internal fun admitsFunctionShellCallOutputContent_Outcome_Exit(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["exit_code"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "exit_code" }
