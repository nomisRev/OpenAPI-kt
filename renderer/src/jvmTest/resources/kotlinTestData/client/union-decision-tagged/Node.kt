package io.github.nomisrev.render.test.client.union.decision.tagged

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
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
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Node.Serializer::class)
public sealed interface Node {
  @Serializable
  public data class Remote(
    public val type: Type,
    public val remoteId: String,
  ) : Node {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("node")
      Node("node"),
      @SerialName("remote")
      Remote("remote"),
      ;
    }
  }

  @Serializable
  public data class Local(
    public val type: Type,
    public val path: String,
  ) : Node {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("node")
      Node("node"),
      @SerialName("local")
      Local("local"),
      ;
    }
  }

  @Serializable
  public data class Leaf(
    public val type: Type,
    public val name: String,
  ) : Node {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("leaf")
      Leaf("leaf"),
      ;
    }
  }

  public object Serializer : KSerializer<Node> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.tagged.Node", PolymorphicKind.SEALED) {
      element("Remote", Remote.serializer().descriptor)
      element("Local", Local.serializer().descriptor)
      element("Leaf", Leaf.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Node {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "node" -> when {
          "remoteId" in value -> when {
            admitsNode_Remote(value, json, true) -> json.decodeCase("Node", "Remote", Remote.serializer(), value)
            admitsNode_Local(value, json, true) -> json.decodeCase("Node", "Local", Local.serializer(), value)
            admitsNode_Remote(value, json, false) -> json.decodeCase("Node", "Remote", Remote.serializer(), value)
            admitsNode_Local(value, json, false) -> json.decodeCase("Node", "Local", Local.serializer(), value)
            else -> json.decodeCase("Node", "Remote", Remote.serializer(), value)
          }
          "path" in value -> when {
            admitsNode_Local(value, json, true) -> json.decodeCase("Node", "Local", Local.serializer(), value)
            admitsNode_Remote(value, json, true) -> json.decodeCase("Node", "Remote", Remote.serializer(), value)
            admitsNode_Local(value, json, false) -> json.decodeCase("Node", "Local", Local.serializer(), value)
            admitsNode_Remote(value, json, false) -> json.decodeCase("Node", "Remote", Remote.serializer(), value)
            else -> json.decodeCase("Node", "Local", Local.serializer(), value)
          }
          else -> throw UnionSerializationException(value, "expected one of the keys [remoteId, path]")
        }
        "remote" -> json.decodeCase("Node", "Remote", Remote.serializer(), value)
        "local" -> json.decodeCase("Node", "Local", Local.serializer(), value)
        "leaf" -> json.decodeCase("Node", "Leaf", Leaf.serializer(), value)
        else -> throw UnionSerializationException(value, "expected 'type' to be one of [node, remote, local, leaf]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Node) {
      when(value) {
        is Remote -> encoder.encodeSerializableValue(Remote.serializer(), value)
        is Local -> encoder.encodeSerializableValue(Local.serializer(), value)
        is Leaf -> encoder.encodeSerializableValue(Leaf.serializer(), value)
      }
    }
  }
}

internal fun admitsNode_Remote(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsNode_Remote_Type(property, json, exact) }
  && admitsRequired(value["remoteId"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "remoteId" -> true; else -> false } }

internal fun admitsNode_Remote_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Node.Remote.Type.serializer().descriptor)

internal fun admitsNode_Local(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsNode_Local_Type(property, json, exact) }
  && admitsRequired(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "path" -> true; else -> false } }

internal fun admitsNode_Local_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Node.Local.Type.serializer().descriptor)

internal fun admitsNode_Leaf(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsNode_Leaf_Type(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "name" -> true; else -> false } }

internal fun admitsNode_Leaf_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Node.Leaf.Type.serializer().descriptor)
