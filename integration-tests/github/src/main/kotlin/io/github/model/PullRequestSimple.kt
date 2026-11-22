package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.time.Instant
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Pull Request Simple
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class PullRequestSimple(
  public val url: String,
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  @SerialName("html_url")
  public val htmlUrl: String,
  @SerialName("diff_url")
  public val diffUrl: String,
  @SerialName("patch_url")
  public val patchUrl: String,
  @SerialName("issue_url")
  public val issueUrl: String,
  @SerialName("commits_url")
  public val commitsUrl: String,
  @SerialName("review_comments_url")
  public val reviewCommentsUrl: String,
  @SerialName("review_comment_url")
  public val reviewCommentUrl: String,
  @SerialName("comments_url")
  public val commentsUrl: String,
  @SerialName("statuses_url")
  public val statusesUrl: String,
  public val number: Long,
  public val state: String,
  public val locked: Boolean,
  public val title: String,
  public val user: NullableSimpleUser?,
  public val body: String?,
  public val labels: List<Labels>,
  public val milestone: NullableMilestone?,
  @SerialName("active_lock_reason")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val activeLockReason: Optional<String> = Optional.Absent,
  @SerialName("created_at")
  public val createdAt: Instant,
  @SerialName("updated_at")
  public val updatedAt: Instant,
  @SerialName("closed_at")
  public val closedAt: Instant?,
  @SerialName("merged_at")
  public val mergedAt: Instant?,
  @SerialName("merge_commit_sha")
  public val mergeCommitSha: String?,
  public val assignee: NullableSimpleUser?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val assignees: List<SimpleUser>? = null,
  @SerialName("requested_reviewers")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val requestedReviewers: List<SimpleUser>? = null,
  @SerialName("requested_teams")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val requestedTeams: List<Team>? = null,
  public val head: Head,
  public val base: Base,
  @SerialName("_links")
  public val links: Links,
  @SerialName("author_association")
  public val authorAssociation: AuthorAssociation,
  @SerialName("auto_merge")
  public val autoMerge: AutoMerge?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val draft: Boolean? = null,
) {
  @Serializable
  public data class Base(
    public val label: String,
    public val ref: String,
    public val repo: Repository,
    public val sha: String,
    public val user: NullableSimpleUser?,
  )

  @Serializable
  public data class Head(
    public val label: String,
    public val ref: String,
    public val repo: Repository,
    public val sha: String,
    public val user: NullableSimpleUser?,
  )

  @Serializable
  public data class Labels(
    public val id: Long,
    @SerialName("node_id")
    public val nodeId: String,
    public val url: String,
    public val name: String,
    public val description: String,
    public val color: String,
    public val default: Boolean,
  )

  @Serializable
  public data class Links(
    public val comments: Link,
    public val commits: Link,
    public val statuses: Link,
    public val html: Link,
    public val issue: Link,
    @SerialName("review_comments")
    public val reviewComments: Link,
    @SerialName("review_comment")
    public val reviewComment: Link,
    public val self: Link,
  )
}

internal fun admitsPullRequestSimple(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["diff_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["patch_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["issue_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["commits_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["review_comments_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["review_comment_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["comments_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["statuses_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["number"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["state"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["locked"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["title"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["user"], json, exact) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsNullable(value["body"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["labels"]) { property -> (property as? JsonArray)?.all { item -> admitsPullRequestSimple_Labels(item, json, exact) } == true }
  && admitsNullable(value["milestone"], json, exact) { property -> admitsNullableMilestone(property, json, exact) }
  && admitsOptional(value["active_lock_reason"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsNullable(value["closed_at"], json, exact) { property -> admitsInstant(property, json, exact) }
  && admitsNullable(value["merged_at"], json, exact) { property -> admitsInstant(property, json, exact) }
  && admitsNullable(value["merge_commit_sha"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["assignee"], json, exact) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsOptional(value["assignees"]) { property -> (property as? JsonArray)?.all { item -> admitsSimpleUser(item, json, exact) } == true }
  && admitsOptional(value["requested_reviewers"]) { property -> (property as? JsonArray)?.all { item -> admitsSimpleUser(item, json, exact) } == true }
  && admitsOptional(value["requested_teams"]) { property -> (property as? JsonArray)?.all { item -> admitsTeam(item, json, exact) } == true }
  && admitsRequired(value["head"]) { property -> admitsPullRequestSimple_Head(property, json, exact) }
  && admitsRequired(value["base"]) { property -> admitsPullRequestSimple_Base(property, json, exact) }
  && admitsRequired(value["_links"]) { property -> admitsPullRequestSimple_Links(property, json, exact) }
  && admitsRequired(value["author_association"]) { property -> admitsAuthorAssociation(property, json, exact) }
  && admitsNullable(value["auto_merge"], json, exact) { property -> admitsAutoMerge(property, json, exact) }
  && admitsOptional(value["draft"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "url", "id", "node_id", "html_url", "diff_url", "patch_url", "issue_url", "commits_url", "review_comments_url", "review_comment_url", "comments_url", "statuses_url", "number", "state", "locked", "title", "user", "body", "labels", "milestone", "active_lock_reason", "created_at", "updated_at", "closed_at", "merged_at", "merge_commit_sha", "assignee", "assignees", "requested_reviewers", "requested_teams", "head", "base", "_links", "author_association", "auto_merge", "draft" -> true; else -> false } }

internal fun admitsPullRequestSimple_Base(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["label"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["ref"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["repo"]) { property -> admitsRepository(property, json, exact) }
  && admitsRequired(value["sha"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["user"], json, exact) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "label", "ref", "repo", "sha", "user" -> true; else -> false } }

internal fun admitsPullRequestSimple_Head(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["label"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["ref"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["repo"]) { property -> admitsRepository(property, json, exact) }
  && admitsRequired(value["sha"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["user"], json, exact) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "label", "ref", "repo", "sha", "user" -> true; else -> false } }

internal fun admitsPullRequestSimple_Labels(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["color"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["default"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "url", "name", "description", "color", "default" -> true; else -> false } }

internal fun admitsPullRequestSimple_Links(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["comments"]) { property -> admitsLink(property, json, exact) }
  && admitsRequired(value["commits"]) { property -> admitsLink(property, json, exact) }
  && admitsRequired(value["statuses"]) { property -> admitsLink(property, json, exact) }
  && admitsRequired(value["html"]) { property -> admitsLink(property, json, exact) }
  && admitsRequired(value["issue"]) { property -> admitsLink(property, json, exact) }
  && admitsRequired(value["review_comments"]) { property -> admitsLink(property, json, exact) }
  && admitsRequired(value["review_comment"]) { property -> admitsLink(property, json, exact) }
  && admitsRequired(value["self"]) { property -> admitsLink(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "comments", "commits", "statuses", "html", "issue", "review_comments", "review_comment", "self" -> true; else -> false } }
