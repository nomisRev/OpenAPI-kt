package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.IllegalArgumentException
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate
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

@Serializable(with = DayOrIdOrText.Serializer::class)
@OptIn(ExperimentalUuidApi::class)
public sealed interface DayOrIdOrText {
  @Serializable
  @JvmInline
  public value class CaseDate(
    public val `value`: LocalDate,
  ) : DayOrIdOrText

  @Serializable
  @JvmInline
  public value class CaseUuid(
    public val `value`: Uuid,
  ) : DayOrIdOrText

  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : DayOrIdOrText

  public object Serializer : KSerializer<DayOrIdOrText> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.DayOrIdOrText", PolymorphicKind.SEALED) {
      element("CaseDate", LocalDate.serializer().descriptor)
      element("CaseUuid", Uuid.serializer().descriptor)
      element("CaseString", String.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): DayOrIdOrText {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
      return try {
        CaseDate(json.decodeFromJsonElement(LocalDate.serializer(), value))
      } catch (e: IllegalArgumentException) {
        try {
          CaseUuid(json.decodeFromJsonElement(Uuid.serializer(), value))
        } catch (e: IllegalArgumentException) {
          CaseString(json.decodeFromJsonElement(String.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: DayOrIdOrText) {
      when(value) {
        is CaseDate -> encoder.encodeSerializableValue(LocalDate.serializer(), value.value)
        is CaseUuid -> encoder.encodeSerializableValue(Uuid.serializer(), value.value)
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
      }
    }
  }
}
