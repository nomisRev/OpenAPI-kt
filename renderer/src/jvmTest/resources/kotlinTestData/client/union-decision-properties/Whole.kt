package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Whole(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val total: Long? = null,
)

internal fun admitsWhole(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["total"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "total" }
