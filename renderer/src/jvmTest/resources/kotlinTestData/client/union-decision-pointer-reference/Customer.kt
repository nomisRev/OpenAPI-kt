package io.github.nomisrev.render.test.client.union.decision.pointer.reference

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Customer(
  public val id: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val home: City? = null,
) {
  @Serializable
  public data class City(
    public val city: String,
  )
}

internal fun admitsCustomer_City(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["city"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "city" }
