package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class SearchContextSize(
  public val `value`: String,
) {
  @SerialName("low")
  Low("low"),
  @SerialName("medium")
  Medium("medium"),
  @SerialName("high")
  High("high"),
  ;
}

internal fun admitsSearchContextSize(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, SearchContextSize.serializer().descriptor)
