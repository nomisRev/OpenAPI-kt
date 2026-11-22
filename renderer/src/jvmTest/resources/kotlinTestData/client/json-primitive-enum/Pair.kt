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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

@Serializable(with = Pair.Serializer::class)
public enum class Pair(
  public val `value`: JsonPrimitive,
) {
  X(JsonPrimitive("x")),
  `2`(JsonPrimitive(2)),
  ;

  public object Serializer : KSerializer<Pair> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Pair", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, `value`: Pair) {
      val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
      output.encodeJsonElement(value.value)
    }

    override fun deserialize(decoder: Decoder): Pair {
      val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
      val value = input.decodeJsonElement()
      val member = (value as? JsonPrimitive)?.let { primitive -> Pair.entries.firstOrNull { matches(it.value, primitive) } }
      return member ?: throw SerializationException("Pair has no member with value " + value + "; its members are \"x\", 2")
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

internal fun admitsPair(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonPrimitive && Pair.entries.any { admitsJsonMember(it.value, value) }
