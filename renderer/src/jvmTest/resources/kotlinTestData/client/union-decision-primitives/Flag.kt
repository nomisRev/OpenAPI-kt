package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Boolean
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean

@Serializable(with = Flag.Serializer::class)
public enum class Flag(
  public val `value`: Boolean,
) {
  True(true),
  ;

  internal object Serializer : KSerializer<Flag> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Flag", PrimitiveKind.BOOLEAN)

    override fun serialize(encoder: Encoder, `value`: Flag) {
      encoder.encodeBoolean(value.value)
    }

    override fun deserialize(decoder: Decoder): Flag {
      val value = decoder.decodeBoolean()
      val member = Flag.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""Flag has no member with value $value""")
    }
  }
}

internal fun admitsFlag(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsBoolean(value, exact) && (value as JsonPrimitive).boolean.let { member -> Flag.entries.any { it.value == member } }
