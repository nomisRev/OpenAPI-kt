package io.github.nomisrev.render.test.client.drf.`enum`.branches

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class BlankEnum(
  public val `value`: String,
) {
  @SerialName("")
  Empty(""),
  ;
}

internal fun admitsBlankEnum(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, BlankEnum.serializer().descriptor)
