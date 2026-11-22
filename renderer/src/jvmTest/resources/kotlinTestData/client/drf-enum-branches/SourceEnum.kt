package io.github.nomisrev.render.test.client.drf.`enum`.branches

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class SourceEnum(
  public val `value`: String,
) {
  @SerialName("a")
  A("a"),
  @SerialName("b")
  B("b"),
  ;
}

internal fun admitsSourceEnum(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, SourceEnum.serializer().descriptor)
