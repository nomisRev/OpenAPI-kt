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
public data class PullRequestReviewCommentEvent(
  public val action: String,
  @SerialName("pull_request")
  public val pullRequest: PullRequestMinimal,
  public val comment: Comment,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Comment(
    public val id: Long,
    @SerialName("node_id")
    public val nodeId: String,
    public val url: String,
    @SerialName("pull_request_review_id")
    public val pullRequestReviewId: Long?,
    @SerialName("diff_hunk")
    public val diffHunk: String,
    public val path: String,
    public val position: Long?,
    @SerialName("original_position")
    public val originalPosition: Long,
    @SerialName("subject_type")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val subjectType: Optional<String> = Optional.Absent,
    @SerialName("commit_id")
    public val commitId: String,
    public val user: User?,
    public val body: String,
    @SerialName("created_at")
    public val createdAt: Instant,
    @SerialName("updated_at")
    public val updatedAt: Instant,
    @SerialName("html_url")
    public val htmlUrl: String,
    @SerialName("pull_request_url")
    public val pullRequestUrl: String,
    @SerialName("_links")
    public val links: Links,
    @SerialName("original_commit_id")
    public val originalCommitId: String,
    public val reactions: Reactions,
    @SerialName("in_reply_to_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val inReplyToId: Long? = null,
  ) {
    @Serializable
    public data class Links(
      public val html: Html,
      @SerialName("pull_request")
      public val pullRequest: PullRequest,
      public val self: Self,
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

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Reactions(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val `+1`: Long? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val `-1`: Long? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val confused: Long? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val eyes: Long? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val heart: Long? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val hooray: Long? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val laugh: Long? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val rocket: Long? = null,
      @SerialName("total_count")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val totalCount: Long? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val url: String? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class User(
      @SerialName("avatar_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val avatarUrl: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val deleted: Boolean? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val email: Optional<String> = Optional.Absent,
      @SerialName("events_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val eventsUrl: String? = null,
      @SerialName("followers_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val followersUrl: String? = null,
      @SerialName("following_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val followingUrl: String? = null,
      @SerialName("gists_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val gistsUrl: String? = null,
      @SerialName("gravatar_id")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val gravatarId: String? = null,
      @SerialName("html_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val htmlUrl: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val id: Long? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val login: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val name: String? = null,
      @SerialName("node_id")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val nodeId: String? = null,
      @SerialName("organizations_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val organizationsUrl: String? = null,
      @SerialName("received_events_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val receivedEventsUrl: String? = null,
      @SerialName("repos_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val reposUrl: String? = null,
      @SerialName("site_admin")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val siteAdmin: Boolean? = null,
      @SerialName("starred_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val starredUrl: String? = null,
      @SerialName("subscriptions_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val subscriptionsUrl: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val type: Type? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val url: String? = null,
      @SerialName("user_view_type")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val userViewType: String? = null,
    ) {
      @Serializable
      public enum class Type {
        Bot,
        User,
        Organization,
      }
    }
  }
}

internal fun admitsPullRequestReviewCommentEvent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["action"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["pull_request"]) { property -> admitsPullRequestMinimal(property, json, exact) }
  && admitsRequired(value["comment"]) { property -> admitsPullRequestReviewCommentEvent_Comment(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "action", "pull_request", "comment" -> true; else -> false } }

internal fun admitsPullRequestReviewCommentEvent_Comment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["pull_request_review_id"], json, exact) { property -> admitsLong(property, exact) }
  && admitsRequired(value["diff_hunk"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["position"], json, exact) { property -> admitsLong(property, exact) }
  && admitsRequired(value["original_position"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["subject_type"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["commit_id"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["user"], json, exact) { property -> admitsPullRequestReviewCommentEvent_Comment_User(property, json, exact) }
  && admitsRequired(value["body"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["pull_request_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["_links"]) { property -> admitsPullRequestReviewCommentEvent_Comment_Links(property, json, exact) }
  && admitsRequired(value["original_commit_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["reactions"]) { property -> admitsPullRequestReviewCommentEvent_Comment_Reactions(property, json, exact) }
  && admitsOptional(value["in_reply_to_id"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "url", "pull_request_review_id", "diff_hunk", "path", "position", "original_position", "subject_type", "commit_id", "user", "body", "created_at", "updated_at", "html_url", "pull_request_url", "_links", "original_commit_id", "reactions", "in_reply_to_id" -> true; else -> false } }

internal fun admitsPullRequestReviewCommentEvent_Comment_Links(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["html"]) { property -> admitsPullRequestReviewCommentEvent_Comment_Links_Html(property, json, exact) }
  && admitsRequired(value["pull_request"]) { property -> admitsPullRequestReviewCommentEvent_Comment_Links_PullRequest(property, json, exact) }
  && admitsRequired(value["self"]) { property -> admitsPullRequestReviewCommentEvent_Comment_Links_Self(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "html", "pull_request", "self" -> true; else -> false } }

internal fun admitsPullRequestReviewCommentEvent_Comment_Links_Html(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["href"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "href" }

internal fun admitsPullRequestReviewCommentEvent_Comment_Links_PullRequest(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["href"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "href" }

internal fun admitsPullRequestReviewCommentEvent_Comment_Links_Self(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["href"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "href" }

internal fun admitsPullRequestReviewCommentEvent_Comment_Reactions(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["+1"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["-1"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["confused"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["eyes"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["heart"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["hooray"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["laugh"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["rocket"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["total_count"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "+1", "-1", "confused", "eyes", "heart", "hooray", "laugh", "rocket", "total_count", "url" -> true; else -> false } }

internal fun admitsPullRequestReviewCommentEvent_Comment_User(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["avatar_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["deleted"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["email"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["events_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["followers_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["following_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["gists_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["gravatar_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["id"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["login"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["organizations_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["received_events_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["repos_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["site_admin"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["starred_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["subscriptions_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["type"], json, exact) { property -> admitsPullRequestReviewCommentEvent_Comment_User_Type(property, json, exact) }
  && admitsOptional(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["user_view_type"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "avatar_url", "deleted", "email", "events_url", "followers_url", "following_url", "gists_url", "gravatar_id", "html_url", "id", "login", "name", "node_id", "organizations_url", "received_events_url", "repos_url", "site_admin", "starred_url", "subscriptions_url", "type", "url", "user_view_type" -> true; else -> false } }

internal fun admitsPullRequestReviewCommentEvent_Comment_User_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, PullRequestReviewCommentEvent.Comment.User.Type.serializer().descriptor)
