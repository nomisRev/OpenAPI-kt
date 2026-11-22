package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@JsonClassDiscriminator("type")
@Serializable
public sealed interface Payment {
  @SerialName("card")
  @Serializable
  public data class Card(
    public val number: String,
  ) : Payment

  @SerialName("bank")
  @Serializable
  public data class Bank(
    public val iban: String,
  ) : Payment
}

internal fun admitsPayment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "card" -> admitsPayment_Card(body, json, exact)
    "bank" -> admitsPayment_Bank(body, json, exact)
    else -> false
  }
}

internal fun admitsPayment_Card(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["number"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "number" }

internal fun admitsPayment_Bank(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["iban"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "iban" }
