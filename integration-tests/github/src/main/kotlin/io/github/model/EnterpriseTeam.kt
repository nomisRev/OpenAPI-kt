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
 * Group of enterprise owners and/or members
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class EnterpriseTeam(
  public val id: Long,
  public val name: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val description: String? = null,
  public val slug: String,
  public val url: String,
  @SerialName("sync_to_organizations")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val syncToOrganizations: String? = null,
  @SerialName("organization_selection_type")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val organizationSelectionType: String? = null,
  @SerialName("group_id")
  public val groupId: String?,
  @SerialName("group_name")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val groupName: Optional<String> = Optional.Absent,
  @SerialName("html_url")
  public val htmlUrl: String,
  @SerialName("members_url")
  public val membersUrl: String,
  @SerialName("created_at")
  public val createdAt: Instant,
  @SerialName("updated_at")
  public val updatedAt: Instant,
)

internal fun admitsEnterpriseTeam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["slug"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["sync_to_organizations"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["organization_selection_type"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["group_id"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["group_name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["members_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "name", "description", "slug", "url", "sync_to_organizations", "organization_selection_type", "group_id", "group_name", "html_url", "members_url", "created_at", "updated_at" -> true; else -> false } }
