package io.github.nomisrev.render.test.client.union.decision.arrays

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

@Serializable(with = BytesOrChunks.Serializer::class)
public sealed interface BytesOrChunks {
  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : BytesOrChunks

  @Serializable
  @JvmInline
  public value class CaseStrings(
    public val `value`: List<String>,
  ) : BytesOrChunks

  public object Serializer : KSerializer<BytesOrChunks> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.BytesOrChunks", PolymorphicKind.SEALED) {
      element("CaseString", String.serializer().descriptor)
      element("CaseStrings", ListSerializer(String.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): BytesOrChunks {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("BytesOrChunks", "CaseString", String.serializer(), value))
        value is JsonArray -> CaseStrings(json.decodeCase("BytesOrChunks", "CaseStrings", ListSerializer(String.serializer()), value))
        else -> throw UnionSerializationException(value, "expected a string or an array")
      }
    }

    override fun serialize(encoder: Encoder, `value`: BytesOrChunks) {
      when(value) {
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
      }
    }
  }
}
