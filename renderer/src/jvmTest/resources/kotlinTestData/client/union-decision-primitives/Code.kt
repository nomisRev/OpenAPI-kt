package io.github.nomisrev.render.test.client.union.decision.primitives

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

@Serializable(with = Code.Serializer::class)
public enum class Code(
  public val `value`: Long,
) {
  `300`(300L),
  `600`(600L),
  ;

  internal object Serializer : KSerializer<Code> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Code", PrimitiveKind.LONG)

    override fun serialize(encoder: Encoder, `value`: Code) {
      encoder.encodeLong(value.value)
    }

    override fun deserialize(decoder: Decoder): Code {
      val value = decoder.decodeLong()
      val member = Code.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""Code has no member with value $value""")
    }
  }
}

internal fun admitsCode(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsLong(value, exact) && (value as JsonPrimitive).long.let { member -> Code.entries.any { it.value == member } }
