package io.github.nomisrev.render.test.client.union.admits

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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = OpenColor.Serializer::class)
public sealed interface OpenColor {
  @Serializable
  @JvmInline
  public value class CaseColor(
    public val `value`: Color,
  ) : OpenColor

  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : OpenColor

  public object Serializer : KSerializer<OpenColor> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.OpenColor", PolymorphicKind.SEALED) {
      element("CaseColor", Color.serializer().descriptor)
      element("CaseString", String.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): OpenColor {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
      return when (value.content) {
        "red", "green" -> CaseColor(json.decodeCase("OpenColor", "CaseColor", Color.serializer(), value))
        else -> CaseString(json.decodeCase("OpenColor", "CaseString", String.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: OpenColor) {
      when(value) {
        is CaseColor -> encoder.encodeSerializableValue(Color.serializer(), value.value)
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
      }
    }
  }
}

internal fun admitsOpenColor(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (!(value is JsonPrimitive && value.isString)) return false
  return when (value.content) {
    "red", "green" -> admitsColor(value, json, exact)
    else -> admitsString(value, json, exact)
  }
}
