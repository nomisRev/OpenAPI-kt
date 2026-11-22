package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Bank(
  public val type: Type,
  public val iban: String,
) {
  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("bank")
    Bank("bank"),
    ;
  }
}

internal fun admitsBank(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsBank_Type(property, json, exact) }
  && admitsRequired(value["iban"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "iban" -> true; else -> false } }

internal fun admitsBank_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Bank.Type.serializer().descriptor)
