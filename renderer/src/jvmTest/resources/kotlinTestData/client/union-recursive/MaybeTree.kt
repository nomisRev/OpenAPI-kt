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
import kotlinx.serialization.builtins.nullable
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

@Serializable(with = MaybeTree.Serializer::class)
public sealed interface MaybeTree {
  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : MaybeTree

  @Serializable
  @JvmInline
  public value class CaseMaybeTreeList(
    public val `value`: List<MaybeTree?>,
  ) : MaybeTree

  public object Serializer : KSerializer<MaybeTree> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.recursive.MaybeTree", PolymorphicKind.SEALED) {
      element("CaseString", String.serializer().descriptor)
      element("CaseMaybeTreeList", deferredDescriptor { ListSerializer(MaybeTree.serializer().nullable).descriptor })
    }

    override fun deserialize(decoder: Decoder): MaybeTree {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("MaybeTree", "CaseString", String.serializer(), value))
        value is JsonArray -> CaseMaybeTreeList(json.decodeCase("MaybeTree", "CaseMaybeTreeList", ListSerializer(MaybeTree.serializer().nullable), value))
        else -> throw UnionSerializationException(value, "expected a string or an array")
      }
    }

    override fun serialize(encoder: Encoder, `value`: MaybeTree) {
      when(value) {
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        is CaseMaybeTreeList -> encoder.encodeSerializableValue(ListSerializer(MaybeTree.serializer().nullable), value.value)
      }
    }
  }
}
