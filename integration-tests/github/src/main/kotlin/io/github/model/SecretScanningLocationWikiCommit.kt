package io.github.model

import kotlin.Boolean
import kotlin.Double
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Represents a 'wiki_commit' secret scanning location type. This location type shows that a secret was detected inside a commit to a repository wiki.
 */
@Serializable
public data class SecretScanningLocationWikiCommit(
  public val path: String,
  @SerialName("start_line")
  public val startLine: Double,
  @SerialName("end_line")
  public val endLine: Double,
  @SerialName("start_column")
  public val startColumn: Double,
  @SerialName("end_column")
  public val endColumn: Double,
  @SerialName("blob_sha")
  public val blobSha: String,
  @SerialName("page_url")
  public val pageUrl: String,
  @SerialName("commit_sha")
  public val commitSha: String,
  @SerialName("commit_url")
  public val commitUrl: String,
)

internal fun admitsSecretScanningLocationWikiCommit(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["start_line"]) { property -> admitsDouble(property, json, exact) }
  && admitsRequired(value["end_line"]) { property -> admitsDouble(property, json, exact) }
  && admitsRequired(value["start_column"]) { property -> admitsDouble(property, json, exact) }
  && admitsRequired(value["end_column"]) { property -> admitsDouble(property, json, exact) }
  && admitsRequired(value["blob_sha"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["page_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["commit_sha"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["commit_url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "path", "start_line", "end_line", "start_column", "end_column", "blob_sha", "page_url", "commit_sha", "commit_url" -> true; else -> false } }
