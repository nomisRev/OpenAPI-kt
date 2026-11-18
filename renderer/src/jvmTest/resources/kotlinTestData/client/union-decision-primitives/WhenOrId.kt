package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.IllegalArgumentException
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

@Serializable(with = WhenOrId.Serializer::class)
@OptIn(
  ExperimentalUuidApi::class,
  ExperimentalTime::class,
)
public sealed interface WhenOrId {
  @Serializable
  @JvmInline
  public value class CaseDateTime(
    public val `value`: Instant,
  ) : WhenOrId

  @Serializable
  @JvmInline
  public value class CaseUuid(
    public val `value`: Uuid,
  ) : WhenOrId

  public object Serializer : KSerializer<WhenOrId> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.WhenOrId", PolymorphicKind.SEALED) {
      element("CaseDateTime", Instant.serializer().descriptor)
      element("CaseUuid", Uuid.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): WhenOrId {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
      return try {
        CaseDateTime(json.decodeFromJsonElement(Instant.serializer(), value))
      } catch (e: IllegalArgumentException) {
        try {
          CaseUuid(json.decodeFromJsonElement(Uuid.serializer(), value))
        } catch (e: IllegalArgumentException) {
          throw UnionSerializationException(value, "expected a string of format date-time or uuid")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: WhenOrId) {
      when(value) {
        is CaseDateTime -> encoder.encodeSerializableValue(Instant.serializer(), value.value)
        is CaseUuid -> encoder.encodeSerializableValue(Uuid.serializer(), value.value)
      }
    }
  }
}
