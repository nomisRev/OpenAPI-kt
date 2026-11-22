package io.github.nomisrev.render.test.client.json.primitive.`enum`

import kotlin.Long
import kotlin.OptIn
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
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = ByInteger.Serializer::class)
public sealed interface ByInteger {
  @Serializable
  @JvmInline
  public value class CaseMixed(
    public val `value`: Mixed,
  ) : ByInteger

  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : ByInteger

  public object Serializer : KSerializer<ByInteger> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.json.primitive.enum.ByInteger", PolymorphicKind.SEALED) {
      element("CaseMixed", Mixed.serializer().descriptor)
      element("CaseLong", Long.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ByInteger {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        (value is JsonPrimitive && value.isString) || (value is JsonPrimitive && !value.isString && value.booleanOrNull != null) -> CaseMixed(json.decodeCase("ByInteger", "CaseMixed", Mixed.serializer(), value))
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> when (value.doubleOrNull) {
          1.0, 1.5 -> CaseMixed(json.decodeCase("ByInteger", "CaseMixed", Mixed.serializer(), value))
          else -> CaseLong(json.decodeCase("ByInteger", "CaseLong", Long.serializer(), value))
        }
        else -> throw UnionSerializationException(value, "expected a string, a number or a boolean")
      }
    }

    override fun serialize(encoder: Encoder, `value`: ByInteger) {
      when(value) {
        is CaseMixed -> encoder.encodeSerializableValue(Mixed.serializer(), value.value)
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
      }
    }
  }
}
