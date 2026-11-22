package io.github.nomisrev.render.test.union.protection.rules

import kotlin.Boolean
import kotlin.Int
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable(with = ProtectionRules.Serializer::class)
public sealed interface ProtectionRules {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class IdAndNodeIdAndTypeAndWaitTimer(
    public val id: Int,
    @SerialName("node_id")
    public val nodeId: String,
    public val type: String,
    @SerialName("wait_timer")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val waitTimer: Int? = null,
  ) : ProtectionRules

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers(
    public val id: Int,
    @SerialName("node_id")
    public val nodeId: String,
    public val type: String,
    @SerialName("prevent_self_review")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val preventSelfReview: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val reviewers: List<String>? = null,
  ) : ProtectionRules

  @Serializable
  public data class IdAndNodeIdAndType(
    public val id: Int,
    @SerialName("node_id")
    public val nodeId: String,
    public val type: String,
  ) : ProtectionRules

  public object Serializer : KSerializer<ProtectionRules> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.union.protection.rules.ProtectionRules", PolymorphicKind.SEALED) {
      element("IdAndNodeIdAndTypeAndWaitTimer", IdAndNodeIdAndTypeAndWaitTimer.serializer().descriptor)
      element("IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers", IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers.serializer().descriptor)
      element("IdAndNodeIdAndType", IdAndNodeIdAndType.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ProtectionRules {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      fun admitted(exact: Boolean): ProtectionRules? = when {
        admitsProtectionRules_IdAndNodeIdAndTypeAndWaitTimer(value, json, exact) -> json.decodeCase("ProtectionRules", "IdAndNodeIdAndTypeAndWaitTimer", IdAndNodeIdAndTypeAndWaitTimer.serializer(), value)
        admitsProtectionRules_IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers(value, json, exact) -> json.decodeCase("ProtectionRules", "IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers", IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers.serializer(), value)
        admitsProtectionRules_IdAndNodeIdAndType(value, json, exact) -> json.decodeCase("ProtectionRules", "IdAndNodeIdAndType", IdAndNodeIdAndType.serializer(), value)
        else -> null
      }
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "wait_timer" in value -> when {
          admitsProtectionRules_IdAndNodeIdAndTypeAndWaitTimer(value, json, true) -> json.decodeCase("ProtectionRules", "IdAndNodeIdAndTypeAndWaitTimer", IdAndNodeIdAndTypeAndWaitTimer.serializer(), value)
          else -> admitted(true) ?: when {
            admitsProtectionRules_IdAndNodeIdAndTypeAndWaitTimer(value, json, false) -> json.decodeCase("ProtectionRules", "IdAndNodeIdAndTypeAndWaitTimer", IdAndNodeIdAndTypeAndWaitTimer.serializer(), value)
            else -> admitted(false) ?: json.decodeCase("ProtectionRules", "IdAndNodeIdAndTypeAndWaitTimer", IdAndNodeIdAndTypeAndWaitTimer.serializer(), value)
          }
        }
        "prevent_self_review" in value || "reviewers" in value -> when {
          admitsProtectionRules_IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers(value, json, true) -> json.decodeCase("ProtectionRules", "IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers", IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers.serializer(), value)
          else -> admitted(true) ?: when {
            admitsProtectionRules_IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers(value, json, false) -> json.decodeCase("ProtectionRules", "IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers", IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers.serializer(), value)
            else -> admitted(false) ?: json.decodeCase("ProtectionRules", "IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers", IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers.serializer(), value)
          }
        }
        else -> when {
          admitsProtectionRules_IdAndNodeIdAndType(value, json, true) -> json.decodeCase("ProtectionRules", "IdAndNodeIdAndType", IdAndNodeIdAndType.serializer(), value)
          else -> admitted(true) ?: when {
            admitsProtectionRules_IdAndNodeIdAndType(value, json, false) -> json.decodeCase("ProtectionRules", "IdAndNodeIdAndType", IdAndNodeIdAndType.serializer(), value)
            else -> admitted(false) ?: json.decodeCase("ProtectionRules", "IdAndNodeIdAndType", IdAndNodeIdAndType.serializer(), value)
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: ProtectionRules) {
      when(value) {
        is IdAndNodeIdAndTypeAndWaitTimer -> encoder.encodeSerializableValue(IdAndNodeIdAndTypeAndWaitTimer.serializer(), value)
        is IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers -> encoder.encodeSerializableValue(IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers.serializer(), value)
        is IdAndNodeIdAndType -> encoder.encodeSerializableValue(IdAndNodeIdAndType.serializer(), value)
      }
    }
  }
}

internal fun admitsProtectionRules_IdAndNodeIdAndTypeAndWaitTimer(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsInt(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["type"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["wait_timer"]) { property -> admitsInt(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "type", "wait_timer" -> true; else -> false } }

internal fun admitsProtectionRules_IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsInt(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["type"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["prevent_self_review"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["reviewers"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "type", "prevent_self_review", "reviewers" -> true; else -> false } }

internal fun admitsProtectionRules_IdAndNodeIdAndType(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsInt(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["type"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "type" -> true; else -> false } }
