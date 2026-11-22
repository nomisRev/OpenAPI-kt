package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.Long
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
import kotlinx.serialization.json.long

@Serializable(with = Big.Serializer::class)
public enum class Big(
  public val `value`: Long,
) {
  `1`(1L),
  `9007199254740993`(9_007_199_254_740_993L),
  ;

  internal object Serializer : KSerializer<Big> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Big", PrimitiveKind.LONG)

    override fun serialize(encoder: Encoder, `value`: Big) {
      encoder.encodeLong(value.value)
    }

    override fun deserialize(decoder: Decoder): Big {
      val value = decoder.decodeLong()
      val member = Big.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""Big has no member with value $value""")
    }
  }
}

internal fun admitsBig(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsLong(value, exact) && (value as JsonPrimitive).long.let { member -> Big.entries.any { it.value == member } }
