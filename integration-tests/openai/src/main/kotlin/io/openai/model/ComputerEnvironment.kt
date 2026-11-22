package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class ComputerEnvironment(
  public val `value`: String,
) {
  @SerialName("windows")
  Windows("windows"),
  @SerialName("mac")
  Mac("mac"),
  @SerialName("linux")
  Linux("linux"),
  @SerialName("ubuntu")
  Ubuntu("ubuntu"),
  @SerialName("browser")
  Browser("browser"),
  ;
}

internal fun admitsComputerEnvironment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ComputerEnvironment.serializer().descriptor)
