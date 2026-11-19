package io.github.nomisrev.openapi.parser

import com.charleskorn.kaml.YamlInput
import com.charleskorn.kaml.YamlNode
import com.charleskorn.kaml.YamlScalar
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = ExpressionOrValue.Serializer::class)
public sealed interface ExpressionOrValue {
  @JvmInline public value class Expression(public val value: String) : ExpressionOrValue

  @JvmInline public value class Value(public val value: JsonElement) : ExpressionOrValue

  public object Serializer : KSerializer<ExpressionOrValue> {
    // Contextual, as JsonElementWithYamlSerializer: a value can be any JSON value, and kaml only hands a map or a list to
    // a decoder whose descriptor is not a primitive.
    @OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)
    override val descriptor: SerialDescriptor =
      buildSerialDescriptor("ExpressionOrValue", SerialKind.CONTEXTUAL)

    override fun deserialize(decoder: Decoder): ExpressionOrValue =
      when (decoder) {
        is JsonDecoder -> {
          val json = decoder.decodeJsonElement()
          val str = (json as? JsonPrimitive)?.takeIf { it.isString }?.content
          if (str != null && str.startsWith("\$")) Expression(str)
          else Value(json)
        }

        is YamlInput -> {
          val node = decoder.decodeSerializableValue(YamlNode.serializer())
          val str = (node as? YamlScalar)?.content
          if (str != null && str.startsWith("\$")) Expression(str)
          else Value(node.toJsonElement(decoder.scalarStyles))
        }

        else -> {
          val str = decoder.decodeString()
          if (str.startsWith("\$")) Expression(str)
          else Value(JsonPrimitive(str))
        }
      }

    override fun serialize(encoder: Encoder, value: ExpressionOrValue) {
      when (value) {
        is Expression -> encoder.encodeString(value.value)
        is Value -> encoder.encodeSerializableValue(JsonElementWithYamlSerializer, value.value)
      }
    }
  }
}
