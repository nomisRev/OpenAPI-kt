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
public data class NullableTeamSimple(
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  public val url: String,
  @SerialName("members_url")
  public val membersUrl: String,
  public val name: String,
  public val description: String?,
  public val permission: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val privacy: String? = null,
  @SerialName("notification_setting")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val notificationSetting: String? = null,
  @SerialName("html_url")
  public val htmlUrl: String,
  @SerialName("repositories_url")
  public val repositoriesUrl: String,
  public val slug: String,
  @SerialName("ldap_dn")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val ldapDn: String? = null,
  public val type: Type,
  @SerialName("organization_id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val organizationId: Long? = null,
  @SerialName("enterprise_id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val enterpriseId: Long? = null,
) {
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

internal fun admitsNullableTeamSimple(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["members_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["description"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["permission"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["privacy"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["notification_setting"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["repositories_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["slug"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["ldap_dn"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["type"]) { property -> admitsNullableTeamSimple_Type(property, json, exact) }
  && admitsOptional(value["organization_id"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["enterprise_id"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "url", "members_url", "name", "description", "permission", "privacy", "notification_setting", "html_url", "repositories_url", "slug", "ldap_dn", "type", "organization_id", "enterprise_id" -> true; else -> false } }

internal fun admitsNullableTeamSimple_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, NullableTeamSimple.Type.serializer().descriptor)
