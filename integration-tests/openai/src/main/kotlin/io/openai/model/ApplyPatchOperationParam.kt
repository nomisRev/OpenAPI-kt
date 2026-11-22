package io.openai.model

import kotlin.Boolean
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
 * One of the create_file, delete_file, or update_file operations supplied to the apply_patch tool.
 */
@OptIn(ExperimentalSerializationApi::class)
@JsonClassDiscriminator("type")
@Serializable
public sealed interface ApplyPatchOperationParam {
  /**
   * Instruction for creating a new file via the apply_patch tool.
   */
  @SerialName("create_file")
  @Serializable
  public data class CreateFile(
    public val path: String,
    public val diff: String,
  ) : ApplyPatchOperationParam

  /**
   * Instruction for deleting an existing file via the apply_patch tool.
   */
  @SerialName("delete_file")
  @Serializable
  public data class DeleteFile(
    public val path: String,
  ) : ApplyPatchOperationParam

  /**
   * Instruction for updating an existing file via the apply_patch tool.
   */
  @SerialName("update_file")
  @Serializable
  public data class UpdateFile(
    public val path: String,
    public val diff: String,
  ) : ApplyPatchOperationParam
}

internal fun admitsApplyPatchOperationParam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "create_file" -> admitsApplyPatchOperationParam_CreateFile(body, json, exact)
    "delete_file" -> admitsApplyPatchOperationParam_DeleteFile(body, json, exact)
    "update_file" -> admitsApplyPatchOperationParam_UpdateFile(body, json, exact)
    else -> false
  }
}

internal fun admitsApplyPatchOperationParam_CreateFile(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["diff"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "path", "diff" -> true; else -> false } }

internal fun admitsApplyPatchOperationParam_DeleteFile(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "path" }

internal fun admitsApplyPatchOperationParam_UpdateFile(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["diff"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "path", "diff" -> true; else -> false } }
