package io.github.nomisrev.render.test.client.union.decision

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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Maybe.Serializer::class)
public sealed interface Maybe {
  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : Maybe

  @Serializable
  @JvmInline
  public value class CaseCircle(
    public val `value`: Circle,
  ) : Maybe

  public object Serializer : KSerializer<Maybe> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.Maybe", PolymorphicKind.SEALED) {
      element("CaseString", String.serializer().descriptor)
      element("CaseCircle", Circle.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Maybe {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Maybe", "CaseString", String.serializer(), value))
        value is JsonObject -> CaseCircle(json.decodeCase("Maybe", "CaseCircle", Circle.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a string or an object")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Maybe) {
      when(value) {
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        is CaseCircle -> encoder.encodeSerializableValue(Circle.serializer(), value.value)
      }
    }
  }
}
