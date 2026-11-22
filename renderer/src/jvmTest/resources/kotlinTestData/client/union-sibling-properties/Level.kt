package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Boolean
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull

@Serializable(with = Level.Serializer::class)
public sealed interface Level {
  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : Level

  @Serializable(with = Value99.Serializer::class)
  public enum class Value99(
    public val `value`: Long,
  ) : Level {
    `99`(99L),
    ;

    internal object Serializer : KSerializer<Value99> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("Value99", PrimitiveKind.LONG)

      override fun serialize(encoder: Encoder, `value`: Value99) {
        encoder.encodeLong(value.value)
      }

      override fun deserialize(decoder: Decoder): Value99 {
        val value = decoder.decodeLong()
        val member = Value99.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""Value99 has no member with value $value""")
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
      element("Value99", Value99.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Level {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && !value.isString && value.doubleOrNull != null)) throw UnionSerializationException(value, "expected a number")
      return when (value.longOrNull) {
        99L -> json.decodeCase("Level", "Value99", Value99.serializer(), value)
        else -> CaseLong(json.decodeCase("Level", "CaseLong", Long.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: Level) {
      when(value) {
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
        is Value99 -> encoder.encodeSerializableValue(Value99.serializer(), value)
      }
    }
  }
}

internal fun admitsLevel_Value99(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsLong(value, exact) && (value as JsonPrimitive).long.let { member -> Level.Value99.entries.any { it.value == member } }
