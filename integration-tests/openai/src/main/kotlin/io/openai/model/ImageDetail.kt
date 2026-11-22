package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class ImageDetail(
  public val `value`: String,
) {
  @SerialName("low")
  Low("low"),
  @SerialName("high")
  High("high"),
  @SerialName("auto")
  Auto("auto"),
  @SerialName("original")
  Original("original"),
  ;
}

internal fun admitsImageDetail(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ImageDetail.serializer().descriptor)
