package io.github.nomisrev.render.test.client.anyof.combined

import kotlin.Double
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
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
import kotlinx.serialization.json.doubleOrNull

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Measure(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val `value`: Value? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val unit: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val scale: Long? = null,
) {
  @Serializable(with = Value.Serializer::class)
  public sealed interface Value {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : Value

    @Serializable
    @JvmInline
    public value class CaseDouble(
      public val `value`: Double,
    ) : Value

    public object Serializer : KSerializer<Value> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.client.anyof.combined.Measure.Value", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseDouble", Double.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Value {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Measure.Value", "CaseString", String.serializer(), value))
          value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseDouble(json.decodeCase("Measure.Value", "CaseDouble", Double.serializer(), value))
          else -> throw UnionSerializationException(value, "expected a string or a number")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Value) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
        }
      }
    }
  }
}
