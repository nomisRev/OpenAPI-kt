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

@Serializable(with = Pong.Serializer::class)
public sealed interface Pong {
  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : Pong

  @Serializable
  @JvmInline
  public value class CasePingList(
    public val `value`: List<Ping>,
  ) : Pong

  public object Serializer : KSerializer<Pong> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.recursive.Pong", PolymorphicKind.SEALED) {
      element("CaseLong", Long.serializer().descriptor)
      element("CasePingList", deferredDescriptor { ListSerializer(Ping.serializer()).descriptor })
    }

    override fun deserialize(decoder: Decoder): Pong {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("Pong", "CaseLong", Long.serializer(), value))
        value is JsonArray -> CasePingList(json.decodeCase("Pong", "CasePingList", ListSerializer(Ping.serializer()), value))
        else -> throw UnionSerializationException(value, "expected a number or an array")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Pong) {
      when(value) {
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
        is CasePingList -> encoder.encodeSerializableValue(ListSerializer(Ping.serializer()), value.value)
      }
    }
  }
}
