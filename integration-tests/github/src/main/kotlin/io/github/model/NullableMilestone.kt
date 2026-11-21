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

internal fun admitsNullableMilestone(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["url"]) { property -> admitsString(property, json) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json) }
  && admitsRequired(value["labels_url"]) { property -> admitsString(property, json) }
  && admitsRequired(value["id"]) { property -> admitsLong(property) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json) }
  && admitsRequired(value["number"]) { property -> admitsLong(property) }
  && admitsRequired(value["state"]) { property -> admitsNullableMilestone_State(property, json) }
  && admitsRequired(value["title"]) { property -> admitsString(property, json) }
  && admitsNullable(value["description"], json) { property -> admitsString(property, json) }
  && admitsNullable(value["creator"], json) { property -> admitsNullableSimpleUser(property, json) }
  && admitsRequired(value["open_issues"]) { property -> admitsLong(property) }
  && admitsRequired(value["closed_issues"]) { property -> admitsLong(property) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json) }
  && admitsNullable(value["closed_at"], json) { property -> admitsInstant(property, json) }
  && admitsNullable(value["due_on"], json) { property -> admitsInstant(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "url", "html_url", "labels_url", "id", "node_id", "number", "state", "title", "description", "creator", "open_issues", "closed_issues", "created_at", "updated_at", "closed_at", "due_on" -> true; else -> false } }

internal fun admitsNullableMilestone_State(`value`: JsonElement, json: Json): Boolean = admitsEnum(value, json, NullableMilestone.State.serializer().descriptor)
