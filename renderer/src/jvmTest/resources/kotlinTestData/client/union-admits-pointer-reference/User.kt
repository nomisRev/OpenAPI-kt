package io.github.nomisrev.render.test.client.union.admits.pointer.reference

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
public data class User(
  public val id: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val address: Address? = null,
) {
  @Serializable
  public data class Address(
    public val street: String,
  )
}

internal fun admitsUser_Address(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["street"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "street" }
