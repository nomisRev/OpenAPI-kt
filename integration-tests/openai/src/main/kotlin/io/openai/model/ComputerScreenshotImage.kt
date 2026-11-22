package io.openai.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * A computer screenshot image used with the computer use tool.
 *
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class ComputerScreenshotImage(
  @Required
  public val type: Type = Type.ComputerScreenshot,
  @SerialName("image_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val imageUrl: String? = null,
  @SerialName("file_id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val fileId: String? = null,
) {
  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("computer_screenshot")
    ComputerScreenshot("computer_screenshot"),
    ;
  }
}

internal fun admitsComputerScreenshotImage(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsComputerScreenshotImage_Type(property, json, exact) }
  && admitsOptional(value["image_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["file_id"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "image_url", "file_id" -> true; else -> false } }

internal fun admitsComputerScreenshotImage_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ComputerScreenshotImage.Type.serializer().descriptor)
