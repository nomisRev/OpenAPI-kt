package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Boolean
import kotlin.Double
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
import kotlinx.serialization.json.double

@Serializable(with = Share.Serializer::class)
public enum class Share(
  public val `value`: Double,
) {
  `05`(0.5),
  `1`(1.0),
  ;

  internal object Serializer : KSerializer<Share> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Share", PrimitiveKind.DOUBLE)

    override fun serialize(encoder: Encoder, `value`: Share) {
      encoder.encodeDouble(value.value)
    }

    override fun deserialize(decoder: Decoder): Share {
      val value = decoder.decodeDouble()
      val member = Share.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""Share has no member with value $value""")
    }
  }
}

internal fun admitsShare(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsDouble(value, json, exact) && (value as JsonPrimitive).double.let { member -> Share.entries.any { it.value == member } }
