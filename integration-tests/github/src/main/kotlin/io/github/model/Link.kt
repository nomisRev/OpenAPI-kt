package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Hypermedia Link
 */
@Serializable
public data class Link(
  public val href: String,
)

internal fun admitsLink(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["href"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "href" }
