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

@Serializable
public data class GollumEvent(
  public val pages: List<Pages>,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Pages(
    @SerialName("page_name")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val pageName: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val title: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val summary: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val action: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val sha: String? = null,
    @SerialName("html_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val htmlUrl: String? = null,
  )
}

internal fun admitsGollumEvent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["pages"]) { property -> (property as? JsonArray)?.all { item -> admitsGollumEvent_Pages(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> key == "pages" }

internal fun admitsGollumEvent_Pages(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["page_name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["title"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["summary"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["action"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["sha"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "page_name", "title", "summary", "action", "sha", "html_url" -> true; else -> false } }
