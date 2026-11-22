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
 * Groups of organization members that gives permissions on specified repositories.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Team(
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  public val name: String,
  public val slug: String,
  public val description: String?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val privacy: String? = null,
  @SerialName("notification_setting")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val notificationSetting: String? = null,
  public val permission: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val permissions: Permissions? = null,
  public val url: String,
  @SerialName("html_url")
  public val htmlUrl: String,
  @SerialName("members_url")
  public val membersUrl: String,
  @SerialName("repositories_url")
  public val repositoriesUrl: String,
  public val type: Type,
  @SerialName("organization_id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val organizationId: Long? = null,
  @SerialName("enterprise_id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val enterpriseId: Long? = null,
  public val parent: NullableTeamSimple?,
) {
  @Serializable
  public data class Permissions(
    public val pull: Boolean,
    public val triage: Boolean,
    public val push: Boolean,
    public val maintain: Boolean,
    public val admin: Boolean,
  )

  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("enterprise")
    Enterprise("enterprise"),
    @SerialName("organization")
    Organization("organization"),
    ;
  }
}

internal fun admitsTeam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["slug"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["description"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["privacy"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["notification_setting"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["permission"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["permissions"]) { property -> admitsTeam_Permissions(property, json, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["members_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["repositories_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["type"]) { property -> admitsTeam_Type(property, json, exact) }
  && admitsOptional(value["organization_id"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["enterprise_id"]) { property -> admitsLong(property, exact) }
  && admitsNullable(value["parent"], json, exact) { property -> admitsNullableTeamSimple(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "name", "slug", "description", "privacy", "notification_setting", "permission", "permissions", "url", "html_url", "members_url", "repositories_url", "type", "organization_id", "enterprise_id", "parent" -> true; else -> false } }

internal fun admitsTeam_Permissions(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["pull"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["triage"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["push"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["maintain"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["admin"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "pull", "triage", "push", "maintain", "admin" -> true; else -> false } }

internal fun admitsTeam_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Team.Type.serializer().descriptor)
