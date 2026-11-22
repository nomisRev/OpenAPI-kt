package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class InputFidelity(
  public val `value`: String,
) {
  @SerialName("high")
  High("high"),
  @SerialName("low")
  Low("low"),
  ;
}

internal fun admitsInputFidelity(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, InputFidelity.serializer().descriptor)
