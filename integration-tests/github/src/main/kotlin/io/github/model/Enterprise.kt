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
 * An enterprise on GitHub.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Enterprise(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val description: Optional<String> = Optional.Absent,
  @SerialName("html_url")
  public val htmlUrl: String,
  @SerialName("website_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val websiteUrl: Optional<String> = Optional.Absent,
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  public val name: String,
  public val slug: String,
  @SerialName("created_at")
  public val createdAt: Instant?,
  @SerialName("updated_at")
  public val updatedAt: Instant?,
  @SerialName("avatar_url")
  public val avatarUrl: String,
)

internal fun admitsEnterprise(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["website_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["slug"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["created_at"], json, exact) { property -> admitsInstant(property, json, exact) }
  && admitsNullable(value["updated_at"], json, exact) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["avatar_url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "description", "html_url", "website_url", "id", "node_id", "name", "slug", "created_at", "updated_at", "avatar_url" -> true; else -> false } }
