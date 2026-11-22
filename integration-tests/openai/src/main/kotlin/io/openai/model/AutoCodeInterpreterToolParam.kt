package io.openai.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Configuration for a code interpreter container. Optionally specify the IDs of the files to run the code on.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class AutoCodeInterpreterToolParam(
  @Required
  public val type: Type = Type.Auto,
  @SerialName("file_ids")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val fileIds: List<String>? = null,
  @SerialName("memory_limit")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val memoryLimit: Optional<ContainerMemoryLimit> = Optional.Absent,
  @SerialName("network_policy")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val networkPolicy: NetworkPolicy? = null,
) {
  /**
   * Network access policy for the container.
   */
  @OptIn(ExperimentalSerializationApi::class)
  @JsonClassDiscriminator("type")
  @Serializable
  public sealed interface NetworkPolicy {
    @Serializable
    @SerialName("disabled")
    public data object Disabled : NetworkPolicy

    @SerialName("allowlist")
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Allowlist(
      @SerialName("allowed_domains")
      public val allowedDomains: List<String>,
      @SerialName("domain_secrets")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val domainSecrets: List<ContainerNetworkPolicyDomainSecretParam>? = null,
    ) : NetworkPolicy
  }

  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("auto")
    Auto("auto"),
    ;
  }
}

internal fun admitsAutoCodeInterpreterToolParam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsAutoCodeInterpreterToolParam_Type(property, json, exact) }
  && admitsOptional(value["file_ids"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptionalEnum(value["memory_limit"], json, exact) { property -> admitsContainerMemoryLimit(property, json, exact) }
  && admitsOptional(value["network_policy"]) { property -> admitsAutoCodeInterpreterToolParam_NetworkPolicy(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "file_ids", "memory_limit", "network_policy" -> true; else -> false } }

internal fun admitsAutoCodeInterpreterToolParam_NetworkPolicy(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "disabled" -> admitsUnit(body, json)
    "allowlist" -> admitsAutoCodeInterpreterToolParam_NetworkPolicy_Allowlist(body, json, exact)
    else -> false
  }
}

internal fun admitsAutoCodeInterpreterToolParam_NetworkPolicy_Allowlist(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["allowed_domains"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["domain_secrets"]) { property -> (property as? JsonArray)?.all { item -> admitsContainerNetworkPolicyDomainSecretParam(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "allowed_domains", "domain_secrets" -> true; else -> false } }

internal fun admitsAutoCodeInterpreterToolParam_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, AutoCodeInterpreterToolParam.Type.serializer().descriptor)
