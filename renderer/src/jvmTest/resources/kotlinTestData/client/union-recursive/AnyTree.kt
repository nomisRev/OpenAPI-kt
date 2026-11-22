package io.github.nomisrev.render.test.client.union.recursive

import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = AnyTree.Serializer::class)
public sealed interface AnyTree {
  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : AnyTree

  @Serializable
  @JvmInline
  public value class CaseAnyTreeList(
    public val `value`: List<AnyTree>,
  ) : AnyTree

  public object Serializer : KSerializer<AnyTree> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.recursive.AnyTree", PolymorphicKind.SEALED) {
      element("CaseString", String.serializer().descriptor)
      element("CaseAnyTreeList", deferredDescriptor { ListSerializer(AnyTree.serializer()).descriptor })
    }

    override fun deserialize(decoder: Decoder): AnyTree {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("AnyTree", "CaseString", String.serializer(), value))
        value is JsonArray -> CaseAnyTreeList(json.decodeCase("AnyTree", "CaseAnyTreeList", ListSerializer(AnyTree.serializer()), value))
        else -> throw UnionSerializationException(value, "expected a string or an array")
      }
    }

    override fun serialize(encoder: Encoder, `value`: AnyTree) {
      when(value) {
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        is CaseAnyTreeList -> encoder.encodeSerializableValue(ListSerializer(AnyTree.serializer()), value.value)
      }
    }
  }
}
