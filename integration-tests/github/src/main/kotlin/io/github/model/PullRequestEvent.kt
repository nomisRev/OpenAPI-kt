package io.github.model

import kotlin.Boolean
import kotlin.Long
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

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class PullRequestEvent(
  public val action: String,
  public val number: Long,
  @SerialName("pull_request")
  public val pullRequest: PullRequestMinimal,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val assignee: SimpleUser? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val assignees: List<SimpleUser>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val label: Label? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val labels: List<Label>? = null,
)

internal fun admitsPullRequestEvent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["action"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["number"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["pull_request"]) { property -> admitsPullRequestMinimal(property, json, exact) }
  && admitsOptional(value["assignee"]) { property -> admitsSimpleUser(property, json, exact) }
  && admitsOptional(value["assignees"]) { property -> (property as? JsonArray)?.all { item -> admitsSimpleUser(item, json, exact) } == true }
  && admitsOptional(value["label"]) { property -> admitsLabel(property, json, exact) }
  && admitsOptional(value["labels"]) { property -> (property as? JsonArray)?.all { item -> admitsLabel(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "action", "number", "pull_request", "assignee", "assignees", "label", "labels" -> true; else -> false } }
