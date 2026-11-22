package io.github.nomisrev.render.test.`enum`.typed.in_.union

import kotlin.Long
import kotlin.OptIn
import kotlin.String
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

@Serializable(with = Speed.Serializer::class)
public sealed interface Speed {
  @Serializable(with = Value300Or600.Serializer::class)
  public enum class Value300Or600(
    public val `value`: Long,
  ) : Speed {
    `300`(300L),
    `600`(600L),
    ;

    internal object Serializer : KSerializer<Value300Or600> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("Value300Or600", PrimitiveKind.LONG)

      override fun serialize(encoder: Encoder, `value`: Value300Or600) {
        encoder.encodeLong(value.value)
      }

      override fun deserialize(decoder: Decoder): Value300Or600 {
        val value = decoder.decodeLong()
        val member = Value300Or600.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""Value300Or600 has no member with value $value""")
      }
    }
  }

  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : Speed

  public object Serializer : KSerializer<Speed> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.enum.typed.in_.union.Speed", PolymorphicKind.SEALED) {
      element("Value300Or600", Value300Or600.serializer().descriptor)
      element("CaseString", String.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Speed {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Speed", "CaseString", String.serializer(), value))
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> json.decodeCase("Speed", "Value300Or600", Value300Or600.serializer(), value)
        else -> throw UnionSerializationException(value, "expected a string or a number")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Speed) {
      when(value) {
        is Value300Or600 -> encoder.encodeSerializableValue(Value300Or600.serializer(), value)
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
      }
    }
  }
}
