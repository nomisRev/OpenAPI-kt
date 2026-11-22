package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class MaybeColor(
  public val `value`: String,
) {
  @SerialName("red")
  Red("red"),
  @SerialName("green")
  Green("green"),
  ;
}

internal fun admitsMaybeColor(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, MaybeColor.serializer().descriptor)
