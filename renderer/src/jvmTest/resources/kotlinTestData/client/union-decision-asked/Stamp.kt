package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Stamp.Serializer::class)
@OptIn(
  ExperimentalUuidApi::class,
  ExperimentalTime::class,
)
public sealed interface Stamp {
  @Serializable
  @JvmInline
  public value class CaseDateTime(
    public val `value`: Instant,
  ) : Stamp

  @Serializable
  @JvmInline
  public value class CaseUuid(
    public val `value`: Uuid,
  ) : Stamp

  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : Stamp

  public object Serializer : KSerializer<Stamp> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.asked.Stamp", PolymorphicKind.SEALED) {
      element("CaseDateTime", Instant.serializer().descriptor)
      element("CaseUuid", Uuid.serializer().descriptor)
      element("CaseString", String.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Stamp {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
      return when {
        admitsInstant(value, json, false) -> CaseDateTime(json.decodeCase("Stamp", "CaseDateTime", Instant.serializer(), value))
        admitsUuid(value, json, false) -> CaseUuid(json.decodeCase("Stamp", "CaseUuid", Uuid.serializer(), value))
        else -> CaseString(json.decodeCase("Stamp", "CaseString", String.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: Stamp) {
      when(value) {
        is CaseDateTime -> encoder.encodeSerializableValue(Instant.serializer(), value.value)
        is CaseUuid -> encoder.encodeSerializableValue(Uuid.serializer(), value.value)
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
      }
    }
  }
}

internal fun admitsStamp(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (!(value is JsonPrimitive && value.isString)) return false
  return when {
    admitsInstant(value, json, exact) -> true
    admitsUuid(value, json, exact) -> true
    else -> admitsString(value, json, exact)
  }
}
