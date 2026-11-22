package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Invalid(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val carrier: Optional<String> = Optional.Absent,
  public val valid: Valid,
) {
  @Serializable(with = Valid.Serializer::class)
  public enum class Valid(
    public val `value`: Boolean,
  ) {
    False(false),
    ;

    internal object Serializer : KSerializer<Valid> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("Valid", PrimitiveKind.BOOLEAN)

      override fun serialize(encoder: Encoder, `value`: Valid) {
        encoder.encodeBoolean(value.value)
      }

      override fun deserialize(decoder: Decoder): Valid {
        val value = decoder.decodeBoolean()
        val member = Valid.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""Valid has no member with value $value""")
      }
    }
  }
}

internal fun admitsInvalid(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["carrier"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["valid"]) { property -> admitsInvalid_Valid(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "carrier", "valid" -> true; else -> false } }

internal fun admitsInvalid_Valid(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsBoolean(value, exact) && (value as JsonPrimitive).boolean.let { member -> Invalid.Valid.entries.any { it.value == member } }
