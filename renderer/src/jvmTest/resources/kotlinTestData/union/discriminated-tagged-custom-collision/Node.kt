package io.github.nomisrev.render.test.union.discriminated.tagged.custom.collision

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
  public data class TypeAndRemoteId(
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
  public data class TypeAndPath(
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
        buildSerialDescriptor("io.github.nomisrev.render.test.union.discriminated.tagged.custom.collision.Node", PolymorphicKind.SEALED) {
      element("TypeAndRemoteId", TypeAndRemoteId.serializer().descriptor)
      element("TypeAndPath", TypeAndPath.serializer().descriptor)
      element("Leaf", Leaf.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Node {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "node" -> when {
          "remoteId" in value -> when {
            admitsNode_TypeAndRemoteId(value, json, true) -> json.decodeCase("Node", "TypeAndRemoteId", TypeAndRemoteId.serializer(), value)
            admitsNode_TypeAndPath(value, json, true) -> json.decodeCase("Node", "TypeAndPath", TypeAndPath.serializer(), value)
            admitsNode_TypeAndRemoteId(value, json, false) -> json.decodeCase("Node", "TypeAndRemoteId", TypeAndRemoteId.serializer(), value)
            admitsNode_TypeAndPath(value, json, false) -> json.decodeCase("Node", "TypeAndPath", TypeAndPath.serializer(), value)
            else -> json.decodeCase("Node", "TypeAndRemoteId", TypeAndRemoteId.serializer(), value)
          }
          "path" in value -> when {
            admitsNode_TypeAndPath(value, json, true) -> json.decodeCase("Node", "TypeAndPath", TypeAndPath.serializer(), value)
            admitsNode_TypeAndRemoteId(value, json, true) -> json.decodeCase("Node", "TypeAndRemoteId", TypeAndRemoteId.serializer(), value)
            admitsNode_TypeAndPath(value, json, false) -> json.decodeCase("Node", "TypeAndPath", TypeAndPath.serializer(), value)
            admitsNode_TypeAndRemoteId(value, json, false) -> json.decodeCase("Node", "TypeAndRemoteId", TypeAndRemoteId.serializer(), value)
            else -> json.decodeCase("Node", "TypeAndPath", TypeAndPath.serializer(), value)
          }
          else -> throw UnionSerializationException(value, "expected one of the keys [remoteId, path]")
        }
        "remote" -> json.decodeCase("Node", "TypeAndRemoteId", TypeAndRemoteId.serializer(), value)
        "local" -> json.decodeCase("Node", "TypeAndPath", TypeAndPath.serializer(), value)
        "leaf" -> json.decodeCase("Node", "Leaf", Leaf.serializer(), value)
        else -> throw UnionSerializationException(value, "expected 'type' to be one of [node, remote, local, leaf]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Node) {
      when(value) {
        is TypeAndRemoteId -> encoder.encodeSerializableValue(TypeAndRemoteId.serializer(), value)
        is TypeAndPath -> encoder.encodeSerializableValue(TypeAndPath.serializer(), value)
        is Leaf -> encoder.encodeSerializableValue(Leaf.serializer(), value)
      }
    }
  }
}

internal fun admitsNode_TypeAndRemoteId(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsNode_TypeAndRemoteId_Type(property, json, exact) }
  && admitsRequired(value["remoteId"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "remoteId" -> true; else -> false } }

internal fun admitsNode_TypeAndRemoteId_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Node.TypeAndRemoteId.Type.serializer().descriptor)

internal fun admitsNode_TypeAndPath(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsNode_TypeAndPath_Type(property, json, exact) }
  && admitsRequired(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "path" -> true; else -> false } }

internal fun admitsNode_TypeAndPath_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Node.TypeAndPath.Type.serializer().descriptor)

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
