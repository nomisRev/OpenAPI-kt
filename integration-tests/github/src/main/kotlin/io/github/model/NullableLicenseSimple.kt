package io.github.model

import kotlin.Boolean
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
 * License Simple
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class NullableLicenseSimple(
  public val key: String,
  public val name: String,
  public val url: String?,
  @SerialName("spdx_id")
  public val spdxId: String?,
  @SerialName("node_id")
  public val nodeId: String,
  @SerialName("html_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val htmlUrl: String? = null,
)

internal fun admitsNullableLicenseSimple(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["key"]) { property -> admitsString(property, json) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json) }
  && admitsNullable(value["url"], json) { property -> admitsString(property, json) }
  && admitsNullable(value["spdx_id"], json) { property -> admitsString(property, json) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json) }
  && admitsOptional(value["html_url"]) { property -> admitsString(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "key", "name", "url", "spdx_id", "node_id", "html_url" -> true; else -> false } }
