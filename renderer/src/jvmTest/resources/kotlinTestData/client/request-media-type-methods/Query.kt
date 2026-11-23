package io.github.nomisrev.render.test.client.request.media.type.methods

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Query(
  public val query: String,
)

internal fun admitsQuery(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["query"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "query" }
