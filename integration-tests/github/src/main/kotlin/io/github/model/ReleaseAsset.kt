package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.String
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Data related to a release.
 */
@Serializable
public data class ReleaseAsset(
  public val url: String,
  @SerialName("browser_download_url")
  public val browserDownloadUrl: String,
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  public val name: String,
  public val label: String?,
  public val state: State,
  @SerialName("content_type")
  public val contentType: String,
  public val size: Long,
  public val digest: String?,
  @SerialName("download_count")
  public val downloadCount: Long,
  @SerialName("created_at")
  public val createdAt: Instant,
  @SerialName("updated_at")
  public val updatedAt: Instant,
  public val uploader: NullableSimpleUser?,
) {
  @Serializable
  public enum class State(
    public val `value`: String,
  ) {
    @SerialName("uploaded")
    Uploaded("uploaded"),
    @SerialName("open")
    Open("open"),
    ;
  }
}

internal fun admitsReleaseAsset(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["url"]) { property -> admitsString(property, json) }
  && admitsRequired(value["browser_download_url"]) { property -> admitsString(property, json) }
  && admitsRequired(value["id"]) { property -> admitsLong(property) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json) }
  && admitsNullable(value["label"], json) { property -> admitsString(property, json) }
  && admitsRequired(value["state"]) { property -> admitsReleaseAsset_State(property, json) }
  && admitsRequired(value["content_type"]) { property -> admitsString(property, json) }
  && admitsRequired(value["size"]) { property -> admitsLong(property) }
  && admitsNullable(value["digest"], json) { property -> admitsString(property, json) }
  && admitsRequired(value["download_count"]) { property -> admitsLong(property) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json) }
  && admitsNullable(value["uploader"], json) { property -> admitsNullableSimpleUser(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "url", "browser_download_url", "id", "node_id", "name", "label", "state", "content_type", "size", "digest", "download_count", "created_at", "updated_at", "uploader" -> true; else -> false } }

internal fun admitsReleaseAsset_State(`value`: JsonElement, json: Json): Boolean = admitsEnum(value, json, ReleaseAsset.State.serializer().descriptor)
