package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Boolean
import kotlin.Float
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
import kotlinx.serialization.json.float

@Serializable(with = Quarter.Serializer::class)
public enum class Quarter(
  public val `value`: Float,
) {
  `025`(0.25f),
  ;

  internal object Serializer : KSerializer<Quarter> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Quarter", PrimitiveKind.FLOAT)

    override fun serialize(encoder: Encoder, `value`: Quarter) {
      encoder.encodeFloat(value.value)
    }

    override fun deserialize(decoder: Decoder): Quarter {
      val value = decoder.decodeFloat()
      val member = Quarter.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""Quarter has no member with value $value""")
    }
  }
}

internal fun admitsQuarter(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsFloat(value, json, exact) && (value as JsonPrimitive).float.let { member -> Quarter.entries.any { it.value == member } }
