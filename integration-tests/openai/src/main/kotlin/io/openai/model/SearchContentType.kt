package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class SearchContentType(
  public val `value`: String,
) {
  @SerialName("text")
  Text("text"),
  @SerialName("image")
  Image("image"),
  ;
}

internal fun admitsSearchContentType(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, SearchContentType.serializer().descriptor)
