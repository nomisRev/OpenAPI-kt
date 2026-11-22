package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.String
import kotlin.time.Instant
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * A collection of related issues and pull requests.
 */
@Serializable
public data class NullableMilestone(
  public val url: String,
  @SerialName("html_url")
  public val htmlUrl: String,
  @SerialName("labels_url")
  public val labelsUrl: String,
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  public val number: Long,
  @Required
  public val state: State = State.Open,
  public val title: String,
  public val description: String?,
  public val creator: NullableSimpleUser?,
  @SerialName("open_issues")
  public val openIssues: Long,
  @SerialName("closed_issues")
  public val closedIssues: Long,
  @SerialName("created_at")
  public val createdAt: Instant,
  @SerialName("updated_at")
  public val updatedAt: Instant,
  @SerialName("closed_at")
  public val closedAt: Instant?,
  @SerialName("due_on")
  public val dueOn: Instant?,
) {
  @Serializable
  public enum class State(
    public val `value`: String,
  ) {
    @SerialName("open")
    Open("open"),
    @SerialName("closed")
    Closed("closed"),
    ;
  }
}

internal fun admitsNullableMilestone(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["labels_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["number"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["state"]) { property -> admitsNullableMilestone_State(property, json, exact) }
  && admitsRequired(value["title"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["description"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["creator"], json, exact) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsRequired(value["open_issues"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["closed_issues"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsNullable(value["closed_at"], json, exact) { property -> admitsInstant(property, json, exact) }
  && admitsNullable(value["due_on"], json, exact) { property -> admitsInstant(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "url", "html_url", "labels_url", "id", "node_id", "number", "state", "title", "description", "creator", "open_issues", "closed_issues", "created_at", "updated_at", "closed_at", "due_on" -> true; else -> false } }

internal fun admitsNullableMilestone_State(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, NullableMilestone.State.serializer().descriptor)
