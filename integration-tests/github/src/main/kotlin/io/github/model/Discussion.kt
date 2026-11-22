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
 * A Discussion in a repository.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Discussion(
  @SerialName("active_lock_reason")
  public val activeLockReason: String?,
  @SerialName("answer_chosen_at")
  public val answerChosenAt: String?,
  @SerialName("answer_chosen_by")
  public val answerChosenBy: AnswerChosenBy?,
  @SerialName("answer_html_url")
  public val answerHtmlUrl: String?,
  @SerialName("author_association")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val authorAssociation: AuthorAssociation? = null,
  public val body: String,
  public val category: Category,
  public val comments: Long,
  @SerialName("created_at")
  public val createdAt: Instant,
  @SerialName("html_url")
  public val htmlUrl: String,
  public val id: Long,
  public val locked: Boolean,
  @SerialName("node_id")
  public val nodeId: String,
  public val number: Long,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val reactions: Reactions? = null,
  @SerialName("repository_url")
  public val repositoryUrl: String,
  public val state: State,
  @SerialName("state_reason")
  public val stateReason: StateReason?,
  @SerialName("timeline_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val timelineUrl: String? = null,
  public val title: String,
  @SerialName("updated_at")
  public val updatedAt: Instant,
  public val user: User?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val labels: List<Label>? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class AnswerChosenBy(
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
    public val id: Long,
    public val login: String,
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

  @Serializable
  public enum class AuthorAssociation(
    public val `value`: String,
  ) {
    COLLABORATOR("COLLABORATOR"),
    CONTRIBUTOR("CONTRIBUTOR"),
    @SerialName("FIRST_TIMER")
    FIRSTTIMER("FIRST_TIMER"),
    @SerialName("FIRST_TIME_CONTRIBUTOR")
    FIRSTTIMECONTRIBUTOR("FIRST_TIME_CONTRIBUTOR"),
    MANNEQUIN("MANNEQUIN"),
    MEMBER("MEMBER"),
    NONE("NONE"),
    OWNER("OWNER"),
    ;
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Category(
    @SerialName("created_at")
    public val createdAt: Instant,
    public val description: String,
    public val emoji: String,
    public val id: Long,
    @SerialName("is_answerable")
    public val isAnswerable: Boolean,
    public val name: String,
    @SerialName("node_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val nodeId: String? = null,
    @SerialName("repository_id")
    public val repositoryId: Long,
    public val slug: String,
    @SerialName("updated_at")
    public val updatedAt: String,
  )

  @Serializable
  public data class Reactions(
    public val `+1`: Long,
    public val `-1`: Long,
    public val confused: Long,
    public val eyes: Long,
    public val heart: Long,
    public val hooray: Long,
    public val laugh: Long,
    public val rocket: Long,
    @SerialName("total_count")
    public val totalCount: Long,
    public val url: String,
  )

  @Serializable
  public enum class State(
    public val `value`: String,
  ) {
    @SerialName("open")
    Open("open"),
    @SerialName("closed")
    Closed("closed"),
    @SerialName("locked")
    Locked("locked"),
    @SerialName("converting")
    Converting("converting"),
    @SerialName("transferring")
    Transferring("transferring"),
    ;
  }

  @Serializable
  public enum class StateReason(
    public val `value`: String,
  ) {
    @SerialName("resolved")
    Resolved("resolved"),
    @SerialName("outdated")
    Outdated("outdated"),
    @SerialName("duplicate")
    Duplicate("duplicate"),
    @SerialName("reopened")
    Reopened("reopened"),
    ;
  }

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
    public val id: Long,
    public val login: String,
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

internal fun admitsDiscussion(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsNullable(value["active_lock_reason"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["answer_chosen_at"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["answer_chosen_by"], json, exact) { property -> admitsDiscussion_AnswerChosenBy(property, json, exact) }
  && admitsNullable(value["answer_html_url"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["author_association"], json, exact) { property -> admitsDiscussion_AuthorAssociation(property, json, exact) }
  && admitsRequired(value["body"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["category"]) { property -> admitsDiscussion_Category(property, json, exact) }
  && admitsRequired(value["comments"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["locked"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["number"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["reactions"]) { property -> admitsDiscussion_Reactions(property, json, exact) }
  && admitsRequired(value["repository_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["state"]) { property -> admitsDiscussion_State(property, json, exact) }
  && admitsNullableEnum(value["state_reason"], json, exact) { property -> admitsDiscussion_StateReason(property, json, exact) }
  && admitsOptional(value["timeline_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["title"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsNullable(value["user"], json, exact) { property -> admitsDiscussion_User(property, json, exact) }
  && admitsOptional(value["labels"]) { property -> (property as? JsonArray)?.all { item -> admitsLabel(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "active_lock_reason", "answer_chosen_at", "answer_chosen_by", "answer_html_url", "author_association", "body", "category", "comments", "created_at", "html_url", "id", "locked", "node_id", "number", "reactions", "repository_url", "state", "state_reason", "timeline_url", "title", "updated_at", "user", "labels" -> true; else -> false } }

internal fun admitsDiscussion_AnswerChosenBy(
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
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["login"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["organizations_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["received_events_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["repos_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["site_admin"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["starred_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["subscriptions_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["type"], json, exact) { property -> admitsDiscussion_AnswerChosenBy_Type(property, json, exact) }
  && admitsOptional(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["user_view_type"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "avatar_url", "deleted", "email", "events_url", "followers_url", "following_url", "gists_url", "gravatar_id", "html_url", "id", "login", "name", "node_id", "organizations_url", "received_events_url", "repos_url", "site_admin", "starred_url", "subscriptions_url", "type", "url", "user_view_type" -> true; else -> false } }

internal fun admitsDiscussion_AnswerChosenBy_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Discussion.AnswerChosenBy.Type.serializer().descriptor)

internal fun admitsDiscussion_AuthorAssociation(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Discussion.AuthorAssociation.serializer().descriptor)

internal fun admitsDiscussion_Category(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["emoji"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["is_answerable"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["repository_id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["slug"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["updated_at"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "created_at", "description", "emoji", "id", "is_answerable", "name", "node_id", "repository_id", "slug", "updated_at" -> true; else -> false } }

internal fun admitsDiscussion_Reactions(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["+1"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["-1"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["confused"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["eyes"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["heart"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["hooray"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["laugh"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["rocket"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["total_count"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "+1", "-1", "confused", "eyes", "heart", "hooray", "laugh", "rocket", "total_count", "url" -> true; else -> false } }

internal fun admitsDiscussion_State(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Discussion.State.serializer().descriptor)

internal fun admitsDiscussion_StateReason(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Discussion.StateReason.serializer().descriptor)

internal fun admitsDiscussion_User(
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
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["login"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["organizations_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["received_events_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["repos_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["site_admin"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["starred_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["subscriptions_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["type"], json, exact) { property -> admitsDiscussion_User_Type(property, json, exact) }
  && admitsOptional(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["user_view_type"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "avatar_url", "deleted", "email", "events_url", "followers_url", "following_url", "gists_url", "gravatar_id", "html_url", "id", "login", "name", "node_id", "organizations_url", "received_events_url", "repos_url", "site_admin", "starred_url", "subscriptions_url", "type", "url", "user_view_type" -> true; else -> false } }

internal fun admitsDiscussion_User_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Discussion.User.Type.serializer().descriptor)
