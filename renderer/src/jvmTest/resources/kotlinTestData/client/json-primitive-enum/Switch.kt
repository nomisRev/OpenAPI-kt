package io.github.nomisrev.render.test.client.json.primitive.`enum`

import kotlin.Boolean
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

@Serializable(with = Switch.Serializer::class)
public enum class Switch(
  public val `value`: JsonPrimitive,
) {
  On(JsonPrimitive("on")),
  Off(JsonPrimitive("off")),
  `0`(JsonPrimitive(0)),
  `1`(JsonPrimitive(1)),
  ;

  public object Serializer : KSerializer<Switch> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Switch", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, `value`: Switch) {
      val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
      output.encodeJsonElement(value.value)
    }

    override fun deserialize(decoder: Decoder): Switch {
      val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
      val value = input.decodeJsonElement()
      val member = (value as? JsonPrimitive)?.let { primitive -> Switch.entries.firstOrNull { matches(it.value, primitive) } }
      return member ?: throw SerializationException("Switch has no member with value " + value + "; its members are \"on\", \"off\", 0, 1")
    }

    private fun matches(member: JsonPrimitive, `value`: JsonPrimitive): Boolean = when {
      member.isString || value.isString -> member.isString == value.isString && member.content == value.content
      value is JsonNull -> false
      member.content == value.content -> true
      else -> {
        val memberLong = member.longOrNull
        val valueLong = value.longOrNull
        if (memberLong != null && valueLong != null) memberLong == valueLong
        else member.doubleOrNull?.let { it == value.doubleOrNull } == true
      }
    }
  }
}
