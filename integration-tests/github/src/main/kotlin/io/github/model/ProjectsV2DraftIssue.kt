package io.github.model

import kotlin.Boolean
import kotlin.Double
import kotlin.OptIn
import kotlin.String
import kotlin.time.Instant
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * A draft issue in a project
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class ProjectsV2DraftIssue(
  public val id: Double,
  @SerialName("node_id")
  public val nodeId: String,
  public val title: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val body: Optional<String> = Optional.Absent,
  public val user: NullableSimpleUser?,
  @SerialName("created_at")
  public val createdAt: Instant,
  @SerialName("updated_at")
  public val updatedAt: Instant,
)

internal fun admitsProjectsV2DraftIssue(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsDouble(property, json, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["title"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["body"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["user"], json, exact) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "title", "body", "user", "created_at", "updated_at" -> true; else -> false } }
