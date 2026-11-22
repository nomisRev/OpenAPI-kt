package io.github.nomisrev.render.test.client.union.decision.maps

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.Map
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class MapVariable(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val values: Map<String, String>? = null,
)

internal fun admitsMapVariable(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["values"]) { property -> (property as? JsonObject)?.values?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> key == "values" }
