package io.openai.model

import kotlin.OptIn
import kotlin.String
import kotlin.collections.Map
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

/**
 * Optional map of values to substitute in for variables in your
 * prompt. The substitution values can either be strings, or other
 * Response input types like images or files.
 *
 */
@JvmInline
@Serializable
public value class ResponsePromptVariables(
  public val values: Map<String, AdditionalProperties>,
) {
  @Serializable(with = AdditionalProperties.Serializer::class)
  public sealed interface AdditionalProperties {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : AdditionalProperties

    @Serializable
    @JvmInline
    public value class CaseInputTextContent(
      public val `value`: InputTextContent,
    ) : AdditionalProperties

    @Serializable
    @JvmInline
    public value class CaseInputImageContent(
      public val `value`: InputImageContent,
    ) : AdditionalProperties

    @Serializable
    @JvmInline
    public value class CaseInputFileContent(
      public val `value`: InputFileContent,
    ) : AdditionalProperties

    public object Serializer : KSerializer<AdditionalProperties> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.openai.model.ResponsePromptVariables.AdditionalProperties", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseInputTextContent", InputTextContent.serializer().descriptor)
        element("CaseInputImageContent", InputImageContent.serializer().descriptor)
        element("CaseInputFileContent", InputFileContent.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): AdditionalProperties {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("ResponsePromptVariables.AdditionalProperties", "CaseString", String.serializer(), value))
          value is JsonObject -> when ((value["type"] as? JsonPrimitive)?.takeIf { it.isString }?.content) {
            "input_text" -> CaseInputTextContent(json.decodeCase("ResponsePromptVariables.AdditionalProperties", "CaseInputTextContent", InputTextContent.serializer(), value))
            "input_image" -> CaseInputImageContent(json.decodeCase("ResponsePromptVariables.AdditionalProperties", "CaseInputImageContent", InputImageContent.serializer(), value))
            "input_file" -> CaseInputFileContent(json.decodeCase("ResponsePromptVariables.AdditionalProperties", "CaseInputFileContent", InputFileContent.serializer(), value))
            else -> throw UnionSerializationException(value, "expected 'type' to be one of [input_text, input_image, input_file]")
          }
          else -> throw UnionSerializationException(value, "expected a string or an object")
        }
      }

      override fun serialize(encoder: Encoder, `value`: AdditionalProperties) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseInputTextContent -> encoder.encodeSerializableValue(InputTextContent.serializer(), value.value)
          is CaseInputImageContent -> encoder.encodeSerializableValue(InputImageContent.serializer(), value.value)
          is CaseInputFileContent -> encoder.encodeSerializableValue(InputFileContent.serializer(), value.value)
        }
      }
    }
  }
}
