package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class Nully(
  public val `value`: String,
) {
  @SerialName("null")
  Null("null"),
  @SerialName("a")
  A("a"),
  ;
}

internal fun admitsNully(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Nully.serializer().descriptor)
