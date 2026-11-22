package io.openai.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Execute a shell command on the server.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class LocalShellExecAction(
  @Required
  public val type: Type = Type.Exec,
  public val command: List<String>,
  @SerialName("timeout_ms")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val timeoutMs: Optional<Long> = Optional.Absent,
  @SerialName("working_directory")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val workingDirectory: Optional<String> = Optional.Absent,
  public val env: Map<String, String>,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val user: Optional<String> = Optional.Absent,
) {
  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("exec")
    Exec("exec"),
    ;
  }
}

internal fun admitsLocalShellExecAction(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsLocalShellExecAction_Type(property, json, exact) }
  && admitsRequired(value["command"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["timeout_ms"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["working_directory"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["env"]) { property -> (property as? JsonObject)?.values?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["user"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "command", "timeout_ms", "working_directory", "env", "user" -> true; else -> false } }

internal fun admitsLocalShellExecAction_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, LocalShellExecAction.Type.serializer().descriptor)
