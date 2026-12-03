package io.github.nomisrev.render.test.client.binary.json

import kotlin.ByteArray
import kotlin.OptIn
import kotlin.collections.List
import kotlin.jvm.JvmInline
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

@Serializable
public data class Wind(
  public val dir: ByteArray,
  public val images: Images,
) {
  @Serializable(with = Images.Serializer::class)
  public sealed interface Images {
    @Serializable
    @JvmInline
    public value class CaseBinary(
      public val `value`: ByteArray,
    ) : Images

    @Serializable
    @JvmInline
    public value class CaseBinaries(
      public val `value`: List<ByteArray>,
    ) : Images

    public object Serializer : KSerializer<Images> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.client.binary.json.Wind.Images", PolymorphicKind.SEALED) {
        element("CaseBinary", ByteArraySerializer().descriptor)
        element("CaseBinaries", ListSerializer(ByteArraySerializer()).descriptor)
      }

      override fun deserialize(decoder: Decoder): Images {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
        return when (val first = value.firstOrNull()) {
          null -> CaseBinary(json.decodeCase("Wind.Images", "CaseBinary", ByteArraySerializer(), value))
          else -> when {
            first is JsonPrimitive && !first.isString && first.doubleOrNull != null -> CaseBinary(json.decodeCase("Wind.Images", "CaseBinary", ByteArraySerializer(), value))
            first is JsonArray -> CaseBinaries(json.decodeCase("Wind.Images", "CaseBinaries", ListSerializer(ByteArraySerializer()), value))
            else -> throw UnionSerializationException(value, "expected the first element to be a number or an array")
          }
        }
      }

      override fun serialize(encoder: Encoder, `value`: Images) {
        when(value) {
          is CaseBinary -> encoder.encodeSerializableValue(ByteArraySerializer(), value.value)
          is CaseBinaries -> encoder.encodeSerializableValue(ListSerializer(ByteArraySerializer()), value.value)
        }
      }
    }
  }
}
