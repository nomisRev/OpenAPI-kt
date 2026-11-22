package io.github.nomisrev.render.test.client.multipart.ref.union

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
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

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Upload(
  public val label: Label,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val note: String? = null,
) {
  @Serializable(with = Label.Serializer::class)
  public sealed interface Label {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : Label

    @Serializable
    @JvmInline
    public value class CaseLong(
      public val `value`: Long,
    ) : Label

    public object Serializer : KSerializer<Label> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.client.multipart.ref.union.Upload.Label", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseLong", Long.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Label {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Upload.Label", "CaseString", String.serializer(), value))
          value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("Upload.Label", "CaseLong", Long.serializer(), value))
          else -> throw UnionSerializationException(value, "expected a string or a number")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Label) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
        }
      }
    }
  }
}
