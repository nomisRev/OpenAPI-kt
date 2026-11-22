package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class ImageGenActionEnum(
  public val `value`: String,
) {
  @SerialName("generate")
  Generate("generate"),
  @SerialName("edit")
  Edit("edit"),
  @SerialName("auto")
  Auto("auto"),
  ;
}

internal fun admitsImageGenActionEnum(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ImageGenActionEnum.serializer().descriptor)
