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
 * Parameters for a targeting a repository property
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class RepositoryRulesetConditionsRepositoryPropertySpec(
  public val name: String,
  @SerialName("property_values")
  public val propertyValues: List<String>,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val source: Source? = null,
) {
  @Serializable
  public enum class Source(
    public val `value`: String,
  ) {
    @SerialName("custom")
    Custom("custom"),
    @SerialName("system")
    System("system"),
    ;
  }
}

internal fun admitsRepositoryRulesetConditionsRepositoryPropertySpec(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["property_values"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptionalEnum(value["source"], json, exact) { property -> admitsRepositoryRulesetConditionsRepositoryPropertySpec_Source(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "name", "property_values", "source" -> true; else -> false } }

internal fun admitsRepositoryRulesetConditionsRepositoryPropertySpec_Source(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, RepositoryRulesetConditionsRepositoryPropertySpec.Source.serializer().descriptor)
