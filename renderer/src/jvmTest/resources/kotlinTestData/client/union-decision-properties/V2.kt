package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlin.Long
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
import kotlinx.serialization.json.long

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class V2(
  public val version: Version,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val title: String? = null,
) {
  @Serializable(with = Version.Serializer::class)
  public enum class Version(
    public val `value`: Long,
  ) {
    `2`(2L),
    `3`(3L),
    ;

    internal object Serializer : KSerializer<Version> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("Version", PrimitiveKind.LONG)

      override fun serialize(encoder: Encoder, `value`: Version) {
        encoder.encodeLong(value.value)
      }

      override fun deserialize(decoder: Decoder): Version {
        val value = decoder.decodeLong()
        val member = Version.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""Version has no member with value $value""")
      }
    }
  }
}

internal fun admitsV2(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["version"]) { property -> admitsV2_Version(property, json, exact) }
  && admitsOptional(value["title"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "version", "title" -> true; else -> false } }

internal fun admitsV2_Version(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsLong(value, exact) && (value as JsonPrimitive).long.let { member -> V2.Version.entries.any { it.value == member } }
