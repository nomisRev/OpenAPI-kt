package io.github.nomisrev.render.test.client.union.token.kind.dispatch

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = StringOrEnumOrInteger.Serializer::class)
public sealed interface StringOrEnumOrInteger {
  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : StringOrEnumOrInteger

  @Serializable
  public enum class AOrB(
    public val `value`: String,
  ) : StringOrEnumOrInteger {
    @SerialName("a")
    A("a"),
    @SerialName("b")
    B("b"),
    ;
  }

  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : StringOrEnumOrInteger

  public object Serializer : KSerializer<StringOrEnumOrInteger> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.token.kind.dispatch.StringOrEnumOrInteger", PolymorphicKind.SEALED) {
      element("CaseString", String.serializer().descriptor)
      element("AOrB", AOrB.serializer().descriptor)
      element("CaseLong", Long.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): StringOrEnumOrInteger {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> when (value.content) {
          "a", "b" -> json.decodeCase("StringOrEnumOrInteger", "AOrB", AOrB.serializer(), value)
          else -> CaseString(json.decodeCase("StringOrEnumOrInteger", "CaseString", String.serializer(), value))
        }
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("StringOrEnumOrInteger", "CaseLong", Long.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a string or a number")
      }
    }

    override fun serialize(encoder: Encoder, `value`: StringOrEnumOrInteger) {
      when(value) {
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        is AOrB -> encoder.encodeSerializableValue(AOrB.serializer(), value)
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
      }
    }
  }
}

internal fun admitsStringOrEnumOrInteger_AOrB(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, StringOrEnumOrInteger.AOrB.serializer().descriptor)
