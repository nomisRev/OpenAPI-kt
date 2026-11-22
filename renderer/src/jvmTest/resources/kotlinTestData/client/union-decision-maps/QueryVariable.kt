package io.github.nomisrev.render.test.client.union.decision.maps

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
public data class QueryVariable(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val values: Values? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Values(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val query: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val language: String? = null,
  )
}

internal fun admitsQueryVariable(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["values"]) { property -> admitsQueryVariable_Values(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "values" }

internal fun admitsQueryVariable_Values(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["query"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["language"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "query", "language" -> true; else -> false } }
