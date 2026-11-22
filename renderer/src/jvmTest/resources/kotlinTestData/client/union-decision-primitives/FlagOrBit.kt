package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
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
import kotlinx.serialization.json.booleanOrNull

@Serializable(with = FlagOrBit.Serializer::class)
public sealed interface FlagOrBit {
  @Serializable
  @JvmInline
  public value class CaseFlag(
    public val `value`: Flag,
  ) : FlagOrBit

  @Serializable
  @JvmInline
  public value class CaseBoolean(
    public val `value`: Boolean,
  ) : FlagOrBit

  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : FlagOrBit

  public object Serializer : KSerializer<FlagOrBit> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.FlagOrBit", PolymorphicKind.SEALED) {
      element("CaseFlag", Flag.serializer().descriptor)
      element("CaseBoolean", Boolean.serializer().descriptor)
      element("CaseString", String.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): FlagOrBit {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("FlagOrBit", "CaseString", String.serializer(), value))
        value is JsonPrimitive && !value.isString && value.booleanOrNull != null -> when (value.booleanOrNull) {
          true -> CaseFlag(json.decodeCase("FlagOrBit", "CaseFlag", Flag.serializer(), value))
          else -> CaseBoolean(json.decodeCase("FlagOrBit", "CaseBoolean", Boolean.serializer(), value))
        }
        else -> throw UnionSerializationException(value, "expected a string or a boolean")
      }
    }

    override fun serialize(encoder: Encoder, `value`: FlagOrBit) {
      when(value) {
        is CaseFlag -> encoder.encodeSerializableValue(Flag.serializer(), value.value)
        is CaseBoolean -> encoder.encodeSerializableValue(Boolean.serializer(), value.value)
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
      }
    }
  }
}
