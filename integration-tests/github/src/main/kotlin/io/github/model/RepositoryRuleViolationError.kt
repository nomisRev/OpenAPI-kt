package io.github.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Repository rule violation was detected
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class RepositoryRuleViolationError(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val message: String? = null,
  @SerialName("documentation_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val documentationUrl: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val status: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val metadata: Metadata? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Metadata(
    @SerialName("secret_scanning")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val secretScanning: SecretScanning? = null,
  ) {
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class SecretScanning(
      @SerialName("bypass_placeholders")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val bypassPlaceholders: List<BypassPlaceholders>? = null,
    ) {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class BypassPlaceholders(
        @SerialName("placeholder_id")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val placeholderId: SecretScanningPushProtectionBypassPlaceholderId? = null,
        @SerialName("token_type")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val tokenType: String? = null,
      )
    }
  }
}

internal fun admitsRepositoryRuleViolationError(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["message"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["documentation_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["status"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["metadata"]) { property -> admitsRepositoryRuleViolationError_Metadata(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "message", "documentation_url", "status", "metadata" -> true; else -> false } }

internal fun admitsRepositoryRuleViolationError_Metadata(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["secret_scanning"]) { property -> admitsRepositoryRuleViolationError_Metadata_SecretScanning(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "secret_scanning" }

internal fun admitsRepositoryRuleViolationError_Metadata_SecretScanning(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["bypass_placeholders"]) { property -> (property as? JsonArray)?.all { item -> admitsRepositoryRuleViolationError_Metadata_SecretScanning_BypassPlaceholders(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> key == "bypass_placeholders" }

internal fun admitsRepositoryRuleViolationError_Metadata_SecretScanning_BypassPlaceholders(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["placeholder_id"]) { property -> admitsSecretScanningPushProtectionBypassPlaceholderId(property, json, exact) }
  && admitsOptional(value["token_type"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "placeholder_id", "token_type" -> true; else -> false } }
