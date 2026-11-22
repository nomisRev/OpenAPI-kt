package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * A GitHub user.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class NullableSimpleUser(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val name: Optional<String> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val email: Optional<String> = Optional.Absent,
  public val login: String,
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  @SerialName("avatar_url")
  public val avatarUrl: String,
  @SerialName("gravatar_id")
  public val gravatarId: String?,
  public val url: String,
  @SerialName("html_url")
  public val htmlUrl: String,
  @SerialName("followers_url")
  public val followersUrl: String,
  @SerialName("following_url")
  public val followingUrl: String,
  @SerialName("gists_url")
  public val gistsUrl: String,
  @SerialName("starred_url")
  public val starredUrl: String,
  @SerialName("subscriptions_url")
  public val subscriptionsUrl: String,
  @SerialName("organizations_url")
  public val organizationsUrl: String,
  @SerialName("repos_url")
  public val reposUrl: String,
  @SerialName("events_url")
  public val eventsUrl: String,
  @SerialName("received_events_url")
  public val receivedEventsUrl: String,
  public val type: String,
  @SerialName("site_admin")
  public val siteAdmin: Boolean,
  @SerialName("starred_at")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val starredAt: String? = null,
  @SerialName("user_view_type")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val userViewType: String? = null,
)

internal fun admitsNullableSimpleUser(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["email"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["login"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["avatar_url"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["gravatar_id"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["followers_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["following_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["gists_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["starred_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["subscriptions_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["organizations_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["repos_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["events_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["received_events_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["type"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["site_admin"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["starred_at"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["user_view_type"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "name", "email", "login", "id", "node_id", "avatar_url", "gravatar_id", "url", "html_url", "followers_url", "following_url", "gists_url", "starred_url", "subscriptions_url", "organizations_url", "repos_url", "events_url", "received_events_url", "type", "site_admin", "starred_at", "user_view_type" -> true; else -> false } }
