package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class Light(
  public val `value`: String,
) {
  @SerialName("green")
  Green("green"),
  @SerialName("amber")
  Amber("amber"),
  ;
}

internal fun admitsLight(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Light.serializer().descriptor)
