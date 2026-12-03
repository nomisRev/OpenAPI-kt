package io.openai.model

import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/**
 * Uploads a skill either as a directory (multipart `files[]`) or as a single zip file.
 */
@Serializable
public data class CreateSkillBodyJson(
  public val files: Files,
) {
  @Serializable(with = Files.Serializer::class)
  public sealed interface Files {
    @Serializable
    @JvmInline
    public value class CaseStrings(
      public val `value`: List<String>,
    ) : Files

    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : Files

    public object Serializer : KSerializer<Files> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.openai.model.CreateSkillBodyJson.Files", PolymorphicKind.SEALED) {
        element("CaseStrings", ListSerializer(String.serializer()).descriptor)
        element("CaseString", String.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Files {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("CreateSkillBodyJson.Files", "CaseString", String.serializer(), value))
          value is JsonArray -> CaseStrings(json.decodeCase("CreateSkillBodyJson.Files", "CaseStrings", ListSerializer(String.serializer()), value))
          else -> throw UnionSerializationException(value, "expected a string or an array")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Files) {
        when(value) {
          is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        }
      }
    }
  }
}
