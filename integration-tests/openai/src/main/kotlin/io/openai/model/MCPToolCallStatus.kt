package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class MCPToolCallStatus(
  public val `value`: String,
) {
  @SerialName("in_progress")
  InProgress("in_progress"),
  @SerialName("completed")
  Completed("completed"),
  @SerialName("incomplete")
  Incomplete("incomplete"),
  @SerialName("calling")
  Calling("calling"),
  @SerialName("failed")
  Failed("failed"),
  ;
}

internal fun admitsMCPToolCallStatus(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, MCPToolCallStatus.serializer().descriptor)
