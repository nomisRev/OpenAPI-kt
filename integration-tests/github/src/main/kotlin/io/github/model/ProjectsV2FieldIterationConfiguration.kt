package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.datetime.LocalDate
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * The configuration for iteration fields.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class ProjectsV2FieldIterationConfiguration(
  @SerialName("start_date")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val startDate: LocalDate? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val duration: Long? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val iterations: List<Iterations>? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Iterations(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val title: String? = null,
    @SerialName("start_date")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val startDate: LocalDate? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val duration: Long? = null,
  )
}

internal fun admitsProjectsV2FieldIterationConfiguration(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["start_date"]) { property -> admitsLocalDate(property, json, exact) }
  && admitsOptional(value["duration"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["iterations"]) { property -> (property as? JsonArray)?.all { item -> admitsProjectsV2FieldIterationConfiguration_Iterations(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "start_date", "duration", "iterations" -> true; else -> false } }

internal fun admitsProjectsV2FieldIterationConfiguration_Iterations(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["title"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["start_date"]) { property -> admitsLocalDate(property, json, exact) }
  && admitsOptional(value["duration"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "title", "start_date", "duration" -> true; else -> false } }
