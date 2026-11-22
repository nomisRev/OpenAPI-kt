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
 * The type of issue.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class IssueType(
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  public val name: String,
  public val description: String?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val color: Optional<Color> = Optional.Absent,
  @SerialName("created_at")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val createdAt: Instant? = null,
  @SerialName("updated_at")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val updatedAt: Instant? = null,
  @SerialName("is_enabled")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val isEnabled: Boolean? = null,
) {
  @Serializable
  public enum class Color(
    public val `value`: String,
  ) {
    @SerialName("gray")
    Gray("gray"),
    @SerialName("blue")
    Blue("blue"),
    @SerialName("green")
    Green("green"),
    @SerialName("yellow")
    Yellow("yellow"),
    @SerialName("orange")
    Orange("orange"),
    @SerialName("red")
    Red("red"),
    @SerialName("pink")
    Pink("pink"),
    @SerialName("purple")
    Purple("purple"),
    ;
  }
}

internal fun admitsIssueType(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["description"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["color"], json, exact) { property -> admitsIssueType_Color(property, json, exact) }
  && admitsOptional(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsOptional(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsOptional(value["is_enabled"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "name", "description", "color", "created_at", "updated_at", "is_enabled" -> true; else -> false } }

internal fun admitsIssueType_Color(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, IssueType.Color.serializer().descriptor)
