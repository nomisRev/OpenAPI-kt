package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class RankerVersionType(
  public val `value`: String,
) {
  @SerialName("auto")
  Auto("auto"),
  @SerialName("default-2024-11-15")
  Default20241115("default-2024-11-15"),
  ;
}

internal fun admitsRankerVersionType(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, RankerVersionType.serializer().descriptor)
