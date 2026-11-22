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
 * Pull Request Review Comments are comments on a portion of the Pull Request's diff.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class PullRequestReviewComment(
  public val url: String,
  @SerialName("pull_request_review_id")
  public val pullRequestReviewId: Long?,
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  @SerialName("diff_hunk")
  public val diffHunk: String,
  public val path: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val position: Long? = null,
  @SerialName("original_position")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val originalPosition: Long? = null,
  @SerialName("commit_id")
  public val commitId: String,
  @SerialName("original_commit_id")
  public val originalCommitId: String,
  @SerialName("in_reply_to_id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val inReplyToId: Long? = null,
  public val user: NullableSimpleUser?,
  public val body: String,
  @SerialName("created_at")
  public val createdAt: Instant,
  @SerialName("updated_at")
  public val updatedAt: Instant,
  @SerialName("html_url")
  public val htmlUrl: String,
  @SerialName("pull_request_url")
  public val pullRequestUrl: String,
  @SerialName("author_association")
  public val authorAssociation: AuthorAssociation,
  @SerialName("_links")
  public val links: Links,
  @SerialName("start_line")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val startLine: Optional<Long> = Optional.Absent,
  @SerialName("original_start_line")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val originalStartLine: Optional<Long> = Optional.Absent,
  @SerialName("start_side")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val startSide: Optional<StartSide> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val line: Long? = null,
  @SerialName("original_line")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val originalLine: Long? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val side: Side? = null,
  @SerialName("subject_type")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val subjectType: SubjectType? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val reactions: ReactionRollup? = null,
  @SerialName("body_html")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val bodyHtml: String? = null,
  @SerialName("body_text")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val bodyText: String? = null,
) {
  @Serializable
  public data class Links(
    public val self: Self,
    public val html: Html,
    @SerialName("pull_request")
    public val pullRequest: PullRequest,
  ) {
    @Serializable
    public data class Html(
      public val href: String,
    )

    @Serializable
    public data class PullRequest(
      public val href: String,
    )

    @Serializable
    public data class Self(
      public val href: String,
    )
  }

  @Serializable
  public enum class Side {
    LEFT,
    RIGHT,
  }

  @Serializable
  public enum class StartSide {
    LEFT,
    RIGHT,
  }

  @Serializable
  public enum class SubjectType(
    public val `value`: String,
  ) {
    @SerialName("line")
    Line("line"),
    @SerialName("file")
    File("file"),
    ;
  }
}

internal fun admitsPullRequestReviewComment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["pull_request_review_id"], json, exact) { property -> admitsLong(property, exact) }
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["diff_hunk"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["position"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["original_position"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["commit_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["original_commit_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["in_reply_to_id"]) { property -> admitsLong(property, exact) }
  && admitsNullable(value["user"], json, exact) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsRequired(value["body"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["pull_request_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["author_association"]) { property -> admitsAuthorAssociation(property, json, exact) }
  && admitsRequired(value["_links"]) { property -> admitsPullRequestReviewComment_Links(property, json, exact) }
  && admitsOptional(value["start_line"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["original_start_line"]) { property -> admitsLong(property, exact) }
  && admitsOptionalEnum(value["start_side"], json, exact) { property -> admitsPullRequestReviewComment_StartSide(property, json, exact) }
  && admitsOptional(value["line"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["original_line"]) { property -> admitsLong(property, exact) }
  && admitsOptionalEnum(value["side"], json, exact) { property -> admitsPullRequestReviewComment_Side(property, json, exact) }
  && admitsOptionalEnum(value["subject_type"], json, exact) { property -> admitsPullRequestReviewComment_SubjectType(property, json, exact) }
  && admitsOptional(value["reactions"]) { property -> admitsReactionRollup(property, json, exact) }
  && admitsOptional(value["body_html"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["body_text"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "url", "pull_request_review_id", "id", "node_id", "diff_hunk", "path", "position", "original_position", "commit_id", "original_commit_id", "in_reply_to_id", "user", "body", "created_at", "updated_at", "html_url", "pull_request_url", "author_association", "_links", "start_line", "original_start_line", "start_side", "line", "original_line", "side", "subject_type", "reactions", "body_html", "body_text" -> true; else -> false } }

internal fun admitsPullRequestReviewComment_Links(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["self"]) { property -> admitsPullRequestReviewComment_Links_Self(property, json, exact) }
  && admitsRequired(value["html"]) { property -> admitsPullRequestReviewComment_Links_Html(property, json, exact) }
  && admitsRequired(value["pull_request"]) { property -> admitsPullRequestReviewComment_Links_PullRequest(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "self", "html", "pull_request" -> true; else -> false } }

internal fun admitsPullRequestReviewComment_Links_Html(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["href"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "href" }

internal fun admitsPullRequestReviewComment_Links_PullRequest(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["href"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "href" }

internal fun admitsPullRequestReviewComment_Links_Self(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["href"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "href" }

internal fun admitsPullRequestReviewComment_Side(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, PullRequestReviewComment.Side.serializer().descriptor)

internal fun admitsPullRequestReviewComment_StartSide(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, PullRequestReviewComment.StartSide.serializer().descriptor)

internal fun admitsPullRequestReviewComment_SubjectType(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, PullRequestReviewComment.SubjectType.serializer().descriptor)
