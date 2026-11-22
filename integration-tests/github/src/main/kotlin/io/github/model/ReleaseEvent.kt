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

@Serializable
public data class ReleaseEvent(
  public val action: String,
  public val release: Release,
) {
  /**
   * A release.
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Release(
    public val url: String,
    @SerialName("html_url")
    public val htmlUrl: String,
    @SerialName("assets_url")
    public val assetsUrl: String,
    @SerialName("upload_url")
    public val uploadUrl: String,
    @SerialName("tarball_url")
    public val tarballUrl: String?,
    @SerialName("zipball_url")
    public val zipballUrl: String?,
    public val id: Long,
    @SerialName("node_id")
    public val nodeId: String,
    @SerialName("tag_name")
    public val tagName: String,
    @SerialName("target_commitish")
    public val targetCommitish: String,
    public val name: String?,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val body: Optional<String> = Optional.Absent,
    public val draft: Boolean,
    public val prerelease: Boolean,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val immutable: Boolean? = null,
    @SerialName("created_at")
    public val createdAt: Instant,
    @SerialName("published_at")
    public val publishedAt: Instant?,
    @SerialName("updated_at")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val updatedAt: Optional<Instant> = Optional.Absent,
    public val author: SimpleUser,
    public val assets: List<ReleaseAsset>,
    @SerialName("body_html")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val bodyHtml: String? = null,
    @SerialName("body_text")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val bodyText: String? = null,
    @SerialName("mentions_count")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val mentionsCount: Long? = null,
    @SerialName("discussion_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val discussionUrl: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val reactions: ReactionRollup? = null,
    @SerialName("is_short_description_html_truncated")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val isShortDescriptionHtmlTruncated: Boolean? = null,
    @SerialName("short_description_html")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val shortDescriptionHtml: String? = null,
  )
}

internal fun admitsReleaseEvent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["action"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["release"]) { property -> admitsReleaseEvent_Release(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "action", "release" -> true; else -> false } }

internal fun admitsReleaseEvent_Release(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["assets_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["upload_url"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["tarball_url"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["zipball_url"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["tag_name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["target_commitish"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["name"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["body"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["draft"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["prerelease"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["immutable"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsNullable(value["published_at"], json, exact) { property -> admitsInstant(property, json, exact) }
  && admitsOptional(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["author"]) { property -> admitsSimpleUser(property, json, exact) }
  && admitsRequired(value["assets"]) { property -> (property as? JsonArray)?.all { item -> admitsReleaseAsset(item, json, exact) } == true }
  && admitsOptional(value["body_html"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["body_text"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["mentions_count"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["discussion_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["reactions"]) { property -> admitsReactionRollup(property, json, exact) }
  && admitsOptional(value["is_short_description_html_truncated"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["short_description_html"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "url", "html_url", "assets_url", "upload_url", "tarball_url", "zipball_url", "id", "node_id", "tag_name", "target_commitish", "name", "body", "draft", "prerelease", "immutable", "created_at", "published_at", "updated_at", "author", "assets", "body_html", "body_text", "mentions_count", "discussion_url", "reactions", "is_short_description_html_truncated", "short_description_html" -> true; else -> false } }
