package io.github.model

import kotlin.Boolean
import kotlin.Long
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
 * Commit Comment
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class CommitComment(
  @SerialName("html_url")
  public val htmlUrl: String,
  public val url: String,
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  public val body: String,
  public val path: String?,
  public val position: Long?,
  public val line: Long?,
  @SerialName("commit_id")
  public val commitId: String,
  public val user: NullableSimpleUser?,
  @SerialName("created_at")
  public val createdAt: Instant,
  @SerialName("updated_at")
  public val updatedAt: Instant,
  @SerialName("author_association")
  public val authorAssociation: AuthorAssociation,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val reactions: ReactionRollup? = null,
)

internal fun admitsCommitComment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["body"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["path"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["position"], json, exact) { property -> admitsLong(property, exact) }
  && admitsNullable(value["line"], json, exact) { property -> admitsLong(property, exact) }
  && admitsRequired(value["commit_id"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["user"], json, exact) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["author_association"]) { property -> admitsAuthorAssociation(property, json, exact) }
  && admitsOptional(value["reactions"]) { property -> admitsReactionRollup(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "html_url", "url", "id", "node_id", "body", "path", "position", "line", "commit_id", "user", "created_at", "updated_at", "author_association", "reactions" -> true; else -> false } }
