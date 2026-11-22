package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class Size(
  public val `value`: String,
) {
  @SerialName("small")
  Small("small"),
  @SerialName("large")
  Large("large"),
  ;
}

internal fun admitsSize(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Size.serializer().descriptor)
