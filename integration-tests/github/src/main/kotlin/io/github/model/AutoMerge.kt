package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * The status of auto merging a pull request.
 */
@Serializable
public data class AutoMerge(
  @SerialName("enabled_by")
  public val enabledBy: SimpleUser,
  @SerialName("merge_method")
  public val mergeMethod: MergeMethod,
  @SerialName("commit_title")
  public val commitTitle: String,
  @SerialName("commit_message")
  public val commitMessage: String,
) {
  @Serializable
  public enum class MergeMethod(
    public val `value`: String,
  ) {
    @SerialName("merge")
    Merge("merge"),
    @SerialName("squash")
    Squash("squash"),
    @SerialName("rebase")
    Rebase("rebase"),
    ;
  }
}

internal fun admitsAutoMerge(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["enabled_by"]) { property -> admitsSimpleUser(property, json, exact) }
  && admitsRequired(value["merge_method"]) { property -> admitsAutoMerge_MergeMethod(property, json, exact) }
  && admitsRequired(value["commit_title"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["commit_message"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "enabled_by", "merge_method", "commit_title", "commit_message" -> true; else -> false } }

internal fun admitsAutoMerge_MergeMethod(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, AutoMerge.MergeMethod.serializer().descriptor)
