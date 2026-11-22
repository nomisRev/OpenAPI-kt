package io.github.nomisrev.render.test.client.union.decision.primitives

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

@Serializable(with = Ratio.Serializer::class)
public enum class Ratio(
  public val `value`: Double,
) {
  `05`(0.5),
  `15`(1.5),
  ;

  internal object Serializer : KSerializer<Ratio> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Ratio", PrimitiveKind.DOUBLE)

    override fun serialize(encoder: Encoder, `value`: Ratio) {
      encoder.encodeDouble(value.value)
    }

    override fun deserialize(decoder: Decoder): Ratio {
      val value = decoder.decodeDouble()
      val member = Ratio.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""Ratio has no member with value $value""")
    }
  }
}

internal fun admitsRatio(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsDouble(value, json, exact) && (value as JsonPrimitive).double.let { member -> Ratio.entries.any { it.value == member } }
