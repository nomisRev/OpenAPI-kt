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

@Serializable(with = Ping.Serializer::class)
public sealed interface Ping {
  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : Ping

  @Serializable
  @JvmInline
  public value class CasePongList(
    public val `value`: List<Pong>,
  ) : Ping

  public object Serializer : KSerializer<Ping> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.recursive.Ping", PolymorphicKind.SEALED) {
      element("CaseString", String.serializer().descriptor)
      element("CasePongList", deferredDescriptor { ListSerializer(Pong.serializer()).descriptor })
    }

    override fun deserialize(decoder: Decoder): Ping {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Ping", "CaseString", String.serializer(), value))
        value is JsonArray -> CasePongList(json.decodeCase("Ping", "CasePongList", ListSerializer(Pong.serializer()), value))
        else -> throw UnionSerializationException(value, "expected a string or an array")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Ping) {
      when(value) {
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        is CasePongList -> encoder.encodeSerializableValue(ListSerializer(Pong.serializer()), value.value)
      }
    }
  }
}
