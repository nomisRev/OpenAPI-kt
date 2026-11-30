package io.github.nomisrev.render.test.client.scalar.default

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Required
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
import kotlinx.serialization.json.doubleOrNull

@Serializable
public data class SettingsModel(
  @Required
  public val `value`: Value = Value.CaseString("x"),
  @Required
  public val count: CountChoice = CountChoice.CaseLong(Long.MIN_VALUE),
  @Required
  public val minimum: Long = Long.MIN_VALUE,
  @Required
  public val quoted: Quoted? = Quoted.CaseString("1"),
) {
  @Serializable(with = Quoted.Serializer::class)
  public sealed interface Quoted {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : Quoted

    @Serializable
    @JvmInline
    public value class CaseLong(
      public val `value`: Long,
    ) : Quoted

    public object Serializer : KSerializer<Quoted> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.client.scalar.default.SettingsModel.Quoted", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseLong", Long.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Quoted {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("SettingsModel.Quoted", "CaseString", String.serializer(), value))
          value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("SettingsModel.Quoted", "CaseLong", Long.serializer(), value))
          else -> throw UnionSerializationException(value, "expected a string or a number")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Quoted) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
        }
      }
    }
  }

  @Serializable(with = Value.Serializer::class)
  public sealed interface Value {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : Value

    @Serializable
    @JvmInline
    public value class CaseLong(
      public val `value`: Long,
    ) : Value

    public object Serializer : KSerializer<Value> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.client.scalar.default.SettingsModel.Value", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseLong", Long.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Value {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("SettingsModel.Value", "CaseString", String.serializer(), value))
          value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("SettingsModel.Value", "CaseLong", Long.serializer(), value))
          else -> throw UnionSerializationException(value, "expected a string or a number")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Value) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
        }
      }
    }
  }
}
