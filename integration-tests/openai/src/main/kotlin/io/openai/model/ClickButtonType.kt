package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class ClickButtonType(
  public val `value`: String,
) {
  @SerialName("left")
  Left("left"),
  @SerialName("right")
  Right("right"),
  @SerialName("wheel")
  Wheel("wheel"),
  @SerialName("back")
  Back("back"),
  @SerialName("forward")
  Forward("forward"),
  ;
}

internal fun admitsClickButtonType(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ClickButtonType.serializer().descriptor)
