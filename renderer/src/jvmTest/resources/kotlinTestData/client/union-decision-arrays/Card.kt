package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Card(
  public val type: Type,
  public val number: String,
) {
  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("card")
    Card("card"),
    ;
  }
}

internal fun admitsCard(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsCard_Type(property, json, exact) }
  && admitsRequired(value["number"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "number" -> true; else -> false } }

internal fun admitsCard_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Card.Type.serializer().descriptor)
