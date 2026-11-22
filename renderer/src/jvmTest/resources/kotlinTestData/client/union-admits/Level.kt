package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.Int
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
import kotlinx.serialization.json.int

@Serializable(with = Level.Serializer::class)
public enum class Level(
  public val `value`: Int,
) {
  `1`(1),
  `2`(2),
  `3`(3),
  ;

  internal object Serializer : KSerializer<Level> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Level", PrimitiveKind.INT)

    override fun serialize(encoder: Encoder, `value`: Level) {
      encoder.encodeInt(value.value)
    }

    override fun deserialize(decoder: Decoder): Level {
      val value = decoder.decodeInt()
      val member = Level.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""Level has no member with value $value""")
    }
  }
}

internal fun admitsLevel(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsInt(value, exact) && (value as JsonPrimitive).int.let { member -> Level.entries.any { it.value == member } }
