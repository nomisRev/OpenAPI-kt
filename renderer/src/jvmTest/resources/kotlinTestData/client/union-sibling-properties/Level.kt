package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Long
import kotlin.OptIn
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

@Serializable(with = Level.Serializer::class)
public sealed interface Level {
  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : Level

  @Serializable(with = CaseLong2.Serializer::class)
  public enum class CaseLong2(
    public val `value`: Long,
  ) : Level {
    `99`(99L),
    ;

    internal object Serializer : KSerializer<CaseLong2> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("CaseLong2", PrimitiveKind.LONG)

      override fun serialize(encoder: Encoder, `value`: CaseLong2) {
        encoder.encodeLong(value.value)
      }

      override fun deserialize(decoder: Decoder): CaseLong2 {
        val value = decoder.decodeLong()
        val member = CaseLong2.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""CaseLong2 has no member with value $value""")
      }
    }
  }

  public object Serializer : KSerializer<Level> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.sibling.properties.Level", PolymorphicKind.SEALED) {
      element("CaseLong", Long.serializer().descriptor)
      element("CaseLong2", CaseLong2.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Level {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && !value.isString && value.doubleOrNull != null)) throw UnionSerializationException(value, "expected a number")
      return when (value.longOrNull) {
        99L -> json.decodeFromJsonElement(CaseLong2.serializer(), value)
        else -> CaseLong(json.decodeFromJsonElement(Long.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: Level) {
      when(value) {
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
        is CaseLong2 -> encoder.encodeSerializableValue(CaseLong2.serializer(), value)
      }
    }
  }
}
