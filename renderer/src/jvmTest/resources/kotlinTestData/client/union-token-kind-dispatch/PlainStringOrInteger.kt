package io.github.nomisrev.render.test.client.union.token.kind.dispatch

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
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = PlainStringOrInteger.Serializer::class)
public sealed interface PlainStringOrInteger {
  @Serializable
  @JvmInline
  public value class CasePlainString(
    public val `value`: PlainString,
  ) : PlainStringOrInteger

  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : PlainStringOrInteger

  public object Serializer : KSerializer<PlainStringOrInteger> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.token.kind.dispatch.PlainStringOrInteger", PolymorphicKind.SEALED) {
      element("CasePlainString", PlainString.serializer().descriptor)
      element("CaseLong", Long.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): PlainStringOrInteger {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CasePlainString(json.decodeCase("PlainStringOrInteger", "CasePlainString", PlainString.serializer(), value))
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("PlainStringOrInteger", "CaseLong", Long.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a string or a number")
      }
    }

    override fun serialize(encoder: Encoder, `value`: PlainStringOrInteger) {
      when(value) {
        is CasePlainString -> encoder.encodeSerializableValue(PlainString.serializer(), value.value)
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
      }
    }
  }
}
