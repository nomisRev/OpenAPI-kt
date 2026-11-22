package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class ToolSearchExecutionType(
  public val `value`: String,
) {
  @SerialName("server")
  Server("server"),
  @SerialName("client")
  Client("client"),
  ;
}

internal fun admitsToolSearchExecutionType(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ToolSearchExecutionType.serializer().descriptor)
