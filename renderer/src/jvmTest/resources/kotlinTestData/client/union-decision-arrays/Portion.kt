package io.github.nomisrev.render.test.client.union.decision.arrays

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

@Serializable(with = Portion.Serializer::class)
public enum class Portion(
  public val `value`: Float,
) {
  `025`(0.25f),
  `1`(1.0f),
  ;

  internal object Serializer : KSerializer<Portion> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Portion", PrimitiveKind.FLOAT)

    override fun serialize(encoder: Encoder, `value`: Portion) {
      encoder.encodeFloat(value.value)
    }

    override fun deserialize(decoder: Decoder): Portion {
      val value = decoder.decodeFloat()
      val member = Portion.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""Portion has no member with value $value""")
    }
  }
}

internal fun admitsPortion(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsFloat(value, json, exact) && (value as JsonPrimitive).float.let { member -> Portion.entries.any { it.value == member } }
