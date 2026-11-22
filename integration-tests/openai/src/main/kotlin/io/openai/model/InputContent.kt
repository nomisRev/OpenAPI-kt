package io.openai.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@JsonClassDiscriminator("type")
@Serializable
public sealed interface InputContent {
  /**
   * A text input to the model.
   */
  @SerialName("input_text")
  @Serializable
  public data class InputText(
    public val text: String,
  ) : InputContent

  /**
   * An image input to the model. Learn about [image inputs](/docs/guides/vision).
   */
  @SerialName("input_image")
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class InputImage(
    @SerialName("image_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val imageUrl: Optional<String> = Optional.Absent,
    @SerialName("file_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val fileId: Optional<String> = Optional.Absent,
    public val detail: ImageDetail,
  ) : InputContent

  /**
   * A file input to the model.
   */
  @SerialName("input_file")
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class InputFile(
    @SerialName("file_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val fileId: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val filename: String? = null,
    @SerialName("file_data")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val fileData: String? = null,
    @SerialName("file_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val fileUrl: String? = null,
  ) : InputContent
}

internal fun admitsInputContent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "input_text" -> admitsInputContent_InputText(body, json, exact)
    "input_image" -> admitsInputContent_InputImage(body, json, exact)
    "input_file" -> admitsInputContent_InputFile(body, json, exact)
    else -> false
  }
}

internal fun admitsInputContent_InputText(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "text" }

internal fun admitsInputContent_InputImage(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["image_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["file_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["detail"]) { property -> admitsImageDetail(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "image_url", "file_id", "detail" -> true; else -> false } }

internal fun admitsInputContent_InputFile(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["file_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["filename"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["file_data"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["file_url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "file_id", "filename", "file_data", "file_url" -> true; else -> false } }
