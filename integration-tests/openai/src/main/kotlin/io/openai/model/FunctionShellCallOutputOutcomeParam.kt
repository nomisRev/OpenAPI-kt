package io.openai.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * The exit or timeout outcome associated with this shell call.
 */
@OptIn(ExperimentalSerializationApi::class)
@JsonClassDiscriminator("type")
@Serializable
public sealed interface FunctionShellCallOutputOutcomeParam {
  @Serializable
  @SerialName("timeout")
  public data object Timeout : FunctionShellCallOutputOutcomeParam

  /**
   * Indicates that the shell commands finished and returned an exit code.
   */
  @SerialName("exit")
  @Serializable
  public data class Exit(
    @SerialName("exit_code")
    public val exitCode: Long,
  ) : FunctionShellCallOutputOutcomeParam
}

internal fun admitsFunctionShellCallOutputOutcomeParam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "timeout" -> admitsUnit(body, json)
    "exit" -> admitsFunctionShellCallOutputOutcomeParam_Exit(body, json, exact)
    else -> false
  }
}

internal fun admitsFunctionShellCallOutputOutcomeParam_Exit(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["exit_code"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "exit_code" }
