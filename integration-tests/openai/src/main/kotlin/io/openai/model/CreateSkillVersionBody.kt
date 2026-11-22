package io.openai.model

import kotlin.Boolean
import kotlin.ByteArray
import kotlin.OptIn
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ByteArraySerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/**
 * Uploads a new immutable version of a skill.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class CreateSkillVersionBody(
  public val files: Files,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val default: Boolean? = null,
) {
  @Serializable(with = Files.Serializer::class)
  public sealed interface Files {
    @Serializable
    @JvmInline
    public value class CaseBinaries(
      public val `value`: List<ByteArray>,
    ) : Files

    @Serializable
    @JvmInline
    public value class CaseBinary(
      public val `value`: ByteArray,
    ) : Files

    public object Serializer : KSerializer<Files> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.openai.model.CreateSkillVersionBody.Files", PolymorphicKind.SEALED) {
        element("CaseBinaries", ListSerializer(ByteArraySerializer()).descriptor)
        element("CaseBinary", ByteArraySerializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Files {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
        return when (val first = value.firstOrNull()) {
          null -> CaseBinaries(json.decodeCase("CreateSkillVersionBody.Files", "CaseBinaries", ListSerializer(ByteArraySerializer()), value))
          else -> when {
            first is JsonPrimitive && !first.isString && first.doubleOrNull != null -> CaseBinary(json.decodeCase("CreateSkillVersionBody.Files", "CaseBinary", ByteArraySerializer(), value))
            first is JsonArray -> CaseBinaries(json.decodeCase("CreateSkillVersionBody.Files", "CaseBinaries", ListSerializer(ByteArraySerializer()), value))
            else -> throw UnionSerializationException(value, "expected the first element to be a number or an array")
          }
        }
      }

      override fun serialize(encoder: Encoder, `value`: Files) {
        when(value) {
          is CaseBinaries -> encoder.encodeSerializableValue(ListSerializer(ByteArraySerializer()), value.value)
          is CaseBinary -> encoder.encodeSerializableValue(ByteArraySerializer(), value.value)
        }
      }
    }
  }
}
