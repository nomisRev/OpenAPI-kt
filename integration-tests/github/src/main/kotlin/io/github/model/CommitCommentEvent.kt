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

@Serializable
public data class CommitCommentEvent(
  public val action: String,
  public val comment: Comment,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Comment(
    @SerialName("html_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val htmlUrl: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val url: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val id: Long? = null,
    @SerialName("node_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val nodeId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val body: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val path: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val position: Optional<Long> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val line: Optional<Long> = Optional.Absent,
    @SerialName("commit_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val commitId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val user: Optional<NullableSimpleUser> = Optional.Absent,
    @SerialName("created_at")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val createdAt: Instant? = null,
    @SerialName("updated_at")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val updatedAt: Instant? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val reactions: ReactionRollup? = null,
  )
}

internal fun admitsCommitCommentEvent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["action"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["comment"]) { property -> admitsCommitCommentEvent_Comment(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "action", "comment" -> true; else -> false } }

internal fun admitsCommitCommentEvent_Comment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["id"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["body"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["position"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["line"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["commit_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["user"]) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsOptional(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsOptional(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsOptional(value["reactions"]) { property -> admitsReactionRollup(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "html_url", "url", "id", "node_id", "body", "path", "position", "line", "commit_id", "user", "created_at", "updated_at", "reactions" -> true; else -> false } }
