package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.IllegalArgumentException
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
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

@Serializable(with = WhenOrText.Serializer::class)
@OptIn(ExperimentalTime::class)
public sealed interface WhenOrText {
  @Serializable
  @JvmInline
  public value class CaseDateTime(
    public val `value`: Instant,
  ) : WhenOrText

  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : WhenOrText

  public object Serializer : KSerializer<WhenOrText> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.WhenOrText", PolymorphicKind.SEALED) {
      element("CaseDateTime", Instant.serializer().descriptor)
      element("CaseString", String.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): WhenOrText {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
      return try {
        CaseDateTime(json.decodeFromJsonElement(Instant.serializer(), value))
      } catch (e: IllegalArgumentException) {
        CaseString(json.decodeFromJsonElement(String.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: WhenOrText) {
      when(value) {
        is CaseDateTime -> encoder.encodeSerializableValue(Instant.serializer(), value.value)
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
      }
    }
  }
}
