package io.github.nomisrev.render.test.union.discriminated.tagged.custom.nested.union.case

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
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
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = InputItem.Serializer::class)
public sealed interface InputItem {
  @Serializable
  public data class Message(
    public val type: Type,
    public val role: String,
    public val content: String,
  ) : InputItem {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("message")
      Message("message"),
      ;
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @JsonClassDiscriminator("type")
  @Serializable
  public sealed interface Item : InputItem {
    @SerialName("message")
    @Serializable
    public data class Message(
      public val content: String,
    ) : Item

    @SerialName("function_call")
    @Serializable
    public data class FunctionCall(
      @SerialName("call_id")
      public val callId: String,
    ) : Item
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ItemReference(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val type: Optional<Type> = Optional.Absent,
    public val id: String,
  ) : InputItem {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("item_reference")
      ItemReference("item_reference"),
      ;
    }
  }

  public object Serializer : KSerializer<InputItem> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.union.discriminated.tagged.custom.nested.union.case.InputItem", PolymorphicKind.SEALED) {
      element("Message", Message.serializer().descriptor)
      element("Item", Item.serializer().descriptor)
      element("ItemReference", ItemReference.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): InputItem {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      fun admitted(exact: Boolean): InputItem? = when {
        admitsInputItem_Message(value, json, exact) -> json.decodeCase("InputItem", "Message", Message.serializer(), value)
        admitsInputItem_Item(value, json, exact) -> json.decodeCase("InputItem", "Item", Item.serializer(), value)
        admitsInputItem_ItemReference(value, json, exact) -> json.decodeCase("InputItem", "ItemReference", ItemReference.serializer(), value)
        else -> null
      }
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "type" in value -> when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
          "message" -> when {
            "role" in value -> when {
              admitsInputItem_Message(value, json, true) -> json.decodeCase("InputItem", "Message", Message.serializer(), value)
              admitsInputItem_Item(value, json, true) -> json.decodeCase("InputItem", "Item", Item.serializer(), value)
              admitsInputItem_Message(value, json, false) -> json.decodeCase("InputItem", "Message", Message.serializer(), value)
              admitsInputItem_Item(value, json, false) -> json.decodeCase("InputItem", "Item", Item.serializer(), value)
              else -> json.decodeCase("InputItem", "Message", Message.serializer(), value)
            }
            else -> when {
              admitsInputItem_Item(value, json, true) -> json.decodeCase("InputItem", "Item", Item.serializer(), value)
              admitsInputItem_Message(value, json, true) -> json.decodeCase("InputItem", "Message", Message.serializer(), value)
              admitsInputItem_Item(value, json, false) -> json.decodeCase("InputItem", "Item", Item.serializer(), value)
              admitsInputItem_Message(value, json, false) -> json.decodeCase("InputItem", "Message", Message.serializer(), value)
              else -> json.decodeCase("InputItem", "Item", Item.serializer(), value)
            }
          }
          "function_call" -> json.decodeCase("InputItem", "Item", Item.serializer(), value)
          "item_reference" -> json.decodeCase("InputItem", "ItemReference", ItemReference.serializer(), value)
          else -> throw UnionSerializationException(value, "expected 'type' to be one of [message, function_call, item_reference]")
        }
        else -> when {
          admitsInputItem_ItemReference(value, json, true) -> json.decodeCase("InputItem", "ItemReference", ItemReference.serializer(), value)
          else -> admitted(true) ?: when {
            admitsInputItem_ItemReference(value, json, false) -> json.decodeCase("InputItem", "ItemReference", ItemReference.serializer(), value)
            else -> admitted(false) ?: json.decodeCase("InputItem", "ItemReference", ItemReference.serializer(), value)
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: InputItem) {
      when(value) {
        is Message -> encoder.encodeSerializableValue(Message.serializer(), value)
        is Item -> encoder.encodeSerializableValue(Item.serializer(), value)
        is ItemReference -> encoder.encodeSerializableValue(ItemReference.serializer(), value)
      }
    }
  }
}

internal fun admitsInputItem_Message(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsInputItem_Message_Type(property, json, exact) }
  && admitsRequired(value["role"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["content"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "role", "content" -> true; else -> false } }

internal fun admitsInputItem_Message_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, InputItem.Message.Type.serializer().descriptor)

internal fun admitsInputItem_Item(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "message" -> admitsInputItem_Item_Message(body, json, exact)
    "function_call" -> admitsInputItem_Item_FunctionCall(body, json, exact)
    else -> false
  }
}

internal fun admitsInputItem_Item_Message(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["content"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "content" }

internal fun admitsInputItem_Item_FunctionCall(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["call_id"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "call_id" }

internal fun admitsInputItem_ItemReference(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptionalEnum(value["type"], json, exact) { property -> admitsInputItem_ItemReference_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id" -> true; else -> false } }

internal fun admitsInputItem_ItemReference_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, InputItem.ItemReference.Type.serializer().descriptor)
