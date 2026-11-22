package io.github.nomisrev.render.test.client.union.recursive

import kotlin.Long
import kotlin.OptIn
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
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = Holder.Serializer::class)
public sealed interface Holder {
  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : Holder

  @Serializable
  @JvmInline
  public value class CaseTreeList(
    public val `value`: List<Tree>,
  ) : Holder

  public object Serializer : KSerializer<Holder> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.recursive.Holder", PolymorphicKind.SEALED) {
      element("CaseLong", Long.serializer().descriptor)
      element("CaseTreeList", ListSerializer(Tree.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): Holder {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("Holder", "CaseLong", Long.serializer(), value))
        value is JsonArray -> CaseTreeList(json.decodeCase("Holder", "CaseTreeList", ListSerializer(Tree.serializer()), value))
        else -> throw UnionSerializationException(value, "expected a number or an array")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Holder) {
      when(value) {
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
        is CaseTreeList -> encoder.encodeSerializableValue(ListSerializer(Tree.serializer()), value.value)
      }
    }
  }
}
