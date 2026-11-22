package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Captured stdout and stderr for a portion of a shell tool call output.
 */
@Serializable
public data class FunctionShellCallOutputContentParam(
  public val stdout: String,
  public val stderr: String,
  public val outcome: FunctionShellCallOutputOutcomeParam,
)

internal fun admitsFunctionShellCallOutputContentParam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["stdout"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["stderr"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["outcome"]) { property -> admitsFunctionShellCallOutputOutcomeParam(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "stdout", "stderr", "outcome" -> true; else -> false } }
