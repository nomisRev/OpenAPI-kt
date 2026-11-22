package io.openai.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * A chat message that makes up the prompt or context. May include variable references to the `item` namespace, ie {{item.name}}.
 */
@Serializable(with = CreateEvalItem.Serializer::class)
public sealed interface CreateEvalItem {
  @Serializable
  public data class CaseElse(
    public val role: String,
    public val content: String,
  ) : CreateEvalItem

  @Serializable
  @JvmInline
  public value class CaseEvalItem(
    public val `value`: EvalItem,
  ) : CreateEvalItem

  public object Serializer : KSerializer<CreateEvalItem> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.openai.model.CreateEvalItem", PolymorphicKind.SEALED) {
      element("CaseElse", CaseElse.serializer().descriptor)
      element("CaseEvalItem", EvalItem.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): CreateEvalItem {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "type" in value -> when {
          admitsEvalItem(value, json, true) -> CaseEvalItem(json.decodeCase("CreateEvalItem", "CaseEvalItem", EvalItem.serializer(), value))
          admitsCreateEvalItem_CaseElse(value, json, true) -> json.decodeCase("CreateEvalItem", "CaseElse", CaseElse.serializer(), value)
          admitsEvalItem(value, json, false) -> CaseEvalItem(json.decodeCase("CreateEvalItem", "CaseEvalItem", EvalItem.serializer(), value))
          admitsCreateEvalItem_CaseElse(value, json, false) -> json.decodeCase("CreateEvalItem", "CaseElse", CaseElse.serializer(), value)
          else -> CaseEvalItem(json.decodeCase("CreateEvalItem", "CaseEvalItem", EvalItem.serializer(), value))
        }
        else -> when (val role = value["role"]) {
          null -> throw UnionSerializationException(value, "expected the key 'role'")
          else -> when {
            !(role is JsonPrimitive && role.isString) -> throw UnionSerializationException(value, "expected 'role' to be a string")
            else -> when (role.content) {
              "user", "assistant", "system", "developer" -> when {
                admitsEvalItem(value, json, true) -> CaseEvalItem(json.decodeCase("CreateEvalItem", "CaseEvalItem", EvalItem.serializer(), value))
                admitsCreateEvalItem_CaseElse(value, json, true) -> json.decodeCase("CreateEvalItem", "CaseElse", CaseElse.serializer(), value)
                admitsEvalItem(value, json, false) -> CaseEvalItem(json.decodeCase("CreateEvalItem", "CaseEvalItem", EvalItem.serializer(), value))
                admitsCreateEvalItem_CaseElse(value, json, false) -> json.decodeCase("CreateEvalItem", "CaseElse", CaseElse.serializer(), value)
                else -> CaseEvalItem(json.decodeCase("CreateEvalItem", "CaseEvalItem", EvalItem.serializer(), value))
              }
              else -> when {
                admitsCreateEvalItem_CaseElse(value, json, true) -> json.decodeCase("CreateEvalItem", "CaseElse", CaseElse.serializer(), value)
                admitsEvalItem(value, json, true) -> CaseEvalItem(json.decodeCase("CreateEvalItem", "CaseEvalItem", EvalItem.serializer(), value))
                admitsCreateEvalItem_CaseElse(value, json, false) -> json.decodeCase("CreateEvalItem", "CaseElse", CaseElse.serializer(), value)
                admitsEvalItem(value, json, false) -> CaseEvalItem(json.decodeCase("CreateEvalItem", "CaseEvalItem", EvalItem.serializer(), value))
                else -> json.decodeCase("CreateEvalItem", "CaseElse", CaseElse.serializer(), value)
              }
            }
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: CreateEvalItem) {
      when(value) {
        is CaseElse -> encoder.encodeSerializableValue(CaseElse.serializer(), value)
        is CaseEvalItem -> encoder.encodeSerializableValue(EvalItem.serializer(), value.value)
      }
    }
  }
}

internal fun admitsCreateEvalItem_CaseElse(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["role"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["content"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "role", "content" -> true; else -> false } }
