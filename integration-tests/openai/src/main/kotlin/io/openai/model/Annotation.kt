package io.openai.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * An annotation that applies to a span of output text.
 */
@OptIn(ExperimentalSerializationApi::class)
@JsonClassDiscriminator("type")
@Serializable
public sealed interface Annotation {
  /**
   * A citation to a file.
   */
  @SerialName("file_citation")
  @Serializable
  public data class FileCitation(
    @SerialName("file_id")
    public val fileId: String,
    public val index: Long,
    public val filename: String,
  ) : Annotation

  /**
   * A citation for a web resource used to generate a model response.
   */
  @SerialName("url_citation")
  @Serializable
  public data class UrlCitation(
    public val url: String,
    @SerialName("start_index")
    public val startIndex: Long,
    @SerialName("end_index")
    public val endIndex: Long,
    public val title: String,
  ) : Annotation

  /**
   * A citation for a container file used to generate a model response.
   */
  @SerialName("container_file_citation")
  @Serializable
  public data class ContainerFileCitation(
    @SerialName("container_id")
    public val containerId: String,
    @SerialName("file_id")
    public val fileId: String,
    @SerialName("start_index")
    public val startIndex: Long,
    @SerialName("end_index")
    public val endIndex: Long,
    public val filename: String,
  ) : Annotation

  /**
   * A path to a file.
   *
   */
  @SerialName("file_path")
  @Serializable
  public data class FilePath(
    @SerialName("file_id")
    public val fileId: String,
    public val index: Long,
  ) : Annotation
}

internal fun admitsAnnotation(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "file_citation" -> admitsAnnotation_FileCitation(body, json, exact)
    "url_citation" -> admitsAnnotation_UrlCitation(body, json, exact)
    "container_file_citation" -> admitsAnnotation_ContainerFileCitation(body, json, exact)
    "file_path" -> admitsAnnotation_FilePath(body, json, exact)
    else -> false
  }
}

internal fun admitsAnnotation_FileCitation(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["file_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["index"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["filename"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "file_id", "index", "filename" -> true; else -> false } }

internal fun admitsAnnotation_UrlCitation(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["start_index"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["end_index"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["title"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "url", "start_index", "end_index", "title" -> true; else -> false } }

internal fun admitsAnnotation_ContainerFileCitation(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["container_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["file_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["start_index"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["end_index"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["filename"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "container_id", "file_id", "start_index", "end_index", "filename" -> true; else -> false } }

internal fun admitsAnnotation_FilePath(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["file_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["index"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "file_id", "index" -> true; else -> false } }
