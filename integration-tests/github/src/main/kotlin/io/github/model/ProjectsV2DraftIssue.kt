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

internal fun admitsProjectsV2DraftIssue(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsDouble(property, json) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json) }
  && admitsRequired(value["title"]) { property -> admitsString(property, json) }
  && admitsOptional(value["body"]) { property -> admitsString(property, json) }
  && admitsNullable(value["user"], json) { property -> admitsNullableSimpleUser(property, json) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "title", "body", "user", "created_at", "updated_at" -> true; else -> false } }
