package io.github.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Parameters for a repository ruleset ref name condition
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class RepositoryRulesetConditions(
  @SerialName("ref_name")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val refName: RefName? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class RefName(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val include: List<String>? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val exclude: List<String>? = null,
  )
}

internal fun admitsRepositoryRulesetConditions(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["ref_name"]) { property -> admitsRepositoryRulesetConditions_RefName(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "ref_name" }

internal fun admitsRepositoryRulesetConditions_RefName(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["include"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["exclude"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "include", "exclude" -> true; else -> false } }
