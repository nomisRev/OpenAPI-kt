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
 * Comments provide a way for people to collaborate on an issue.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class NullableIssueComment(
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  public val url: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val body: String? = null,
  @SerialName("body_text")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val bodyText: String? = null,
  @SerialName("body_html")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val bodyHtml: String? = null,
  @SerialName("html_url")
  public val htmlUrl: String,
  public val user: NullableSimpleUser?,
  @SerialName("created_at")
  public val createdAt: Instant,
  @SerialName("updated_at")
  public val updatedAt: Instant,
  @SerialName("issue_url")
  public val issueUrl: String,
  @SerialName("author_association")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val authorAssociation: AuthorAssociation? = null,
  @SerialName("performed_via_github_app")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val performedViaGithubApp: Optional<NullableIntegration> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val reactions: ReactionRollup? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val pin: Optional<NullablePinnedIssueComment> = Optional.Absent,
)

internal fun admitsNullableIssueComment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["body"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["body_text"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["body_html"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["user"], json, exact) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["issue_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["author_association"], json, exact) { property -> admitsAuthorAssociation(property, json, exact) }
  && admitsOptional(value["performed_via_github_app"]) { property -> admitsNullableIntegration(property, json, exact) }
  && admitsOptional(value["reactions"]) { property -> admitsReactionRollup(property, json, exact) }
  && admitsOptional(value["pin"]) { property -> admitsNullablePinnedIssueComment(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "url", "body", "body_text", "body_html", "html_url", "user", "created_at", "updated_at", "issue_url", "author_association", "performed_via_github_app", "reactions", "pin" -> true; else -> false } }
