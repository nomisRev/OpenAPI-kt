package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.OptIn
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
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = WhenOrIdOrAnything.Serializer::class)
@OptIn(
  ExperimentalUuidApi::class,
  ExperimentalTime::class,
)
public sealed interface WhenOrIdOrAnything {
  @Serializable
  @JvmInline
  public value class CaseDateTime(
    public val `value`: Instant,
  ) : WhenOrIdOrAnything

  @Serializable
  @JvmInline
  public value class CaseUuid(
    public val `value`: Uuid,
  ) : WhenOrIdOrAnything

  @Serializable
  @JvmInline
  public value class CaseJsonElement(
    public val `value`: JsonElement,
  ) : WhenOrIdOrAnything

  public object Serializer : KSerializer<WhenOrIdOrAnything> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.WhenOrIdOrAnything", PolymorphicKind.SEALED) {
      element("CaseDateTime", Instant.serializer().descriptor)
      element("CaseUuid", Uuid.serializer().descriptor)
      element("CaseJsonElement", JsonElement.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): WhenOrIdOrAnything {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> when {
          admitsInstant(value, json, false) -> CaseDateTime(json.decodeCase("WhenOrIdOrAnything", "CaseDateTime", Instant.serializer(), value))
          admitsUuid(value, json, false) -> CaseUuid(json.decodeCase("WhenOrIdOrAnything", "CaseUuid", Uuid.serializer(), value))
          else -> when {
            admitsInstant(value, json, true) -> CaseDateTime(json.decodeCase("WhenOrIdOrAnything", "CaseDateTime", Instant.serializer(), value))
            admitsUuid(value, json, true) -> CaseUuid(json.decodeCase("WhenOrIdOrAnything", "CaseUuid", Uuid.serializer(), value))
            admitsInstant(value, json, false) -> CaseDateTime(json.decodeCase("WhenOrIdOrAnything", "CaseDateTime", Instant.serializer(), value))
            admitsUuid(value, json, false) -> CaseUuid(json.decodeCase("WhenOrIdOrAnything", "CaseUuid", Uuid.serializer(), value))
            else -> CaseJsonElement(json.decodeCase("WhenOrIdOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
          }
        }
        else -> when {
          admitsInstant(value, json, true) -> CaseDateTime(json.decodeCase("WhenOrIdOrAnything", "CaseDateTime", Instant.serializer(), value))
          admitsUuid(value, json, true) -> CaseUuid(json.decodeCase("WhenOrIdOrAnything", "CaseUuid", Uuid.serializer(), value))
          admitsInstant(value, json, false) -> CaseDateTime(json.decodeCase("WhenOrIdOrAnything", "CaseDateTime", Instant.serializer(), value))
          admitsUuid(value, json, false) -> CaseUuid(json.decodeCase("WhenOrIdOrAnything", "CaseUuid", Uuid.serializer(), value))
          else -> CaseJsonElement(json.decodeCase("WhenOrIdOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: WhenOrIdOrAnything) {
      when(value) {
        is CaseDateTime -> encoder.encodeSerializableValue(Instant.serializer(), value.value)
        is CaseUuid -> encoder.encodeSerializableValue(Uuid.serializer(), value.value)
        is CaseJsonElement -> encoder.encodeSerializableValue(JsonElement.serializer(), value.value)
      }
    }
  }
}
