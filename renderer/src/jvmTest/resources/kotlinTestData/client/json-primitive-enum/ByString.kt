package io.github.nomisrev.render.test.client.json.primitive.`enum`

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
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = ByString.Serializer::class)
public sealed interface ByString {
  @Serializable
  @JvmInline
  public value class CasePair(
    public val `value`: Pair,
  ) : ByString

  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : ByString

  public object Serializer : KSerializer<ByString> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.json.primitive.enum.ByString", PolymorphicKind.SEALED) {
      element("CasePair", Pair.serializer().descriptor)
      element("CaseString", String.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ByString {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> when (value.content) {
          "x" -> CasePair(json.decodeCase("ByString", "CasePair", Pair.serializer(), value))
          else -> CaseString(json.decodeCase("ByString", "CaseString", String.serializer(), value))
        }
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CasePair(json.decodeCase("ByString", "CasePair", Pair.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a string or a number")
      }
    }

    override fun serialize(encoder: Encoder, `value`: ByString) {
      when(value) {
        is CasePair -> encoder.encodeSerializableValue(Pair.serializer(), value.value)
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
      }
    }
  }
}
