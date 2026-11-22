package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Double
import kotlin.OptIn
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
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = SharesOrAmounts.Serializer::class)
public sealed interface SharesOrAmounts {
  @Serializable
  @JvmInline
  public value class CaseShareList(
    public val `value`: List<Share>,
  ) : SharesOrAmounts

  @Serializable
  @JvmInline
  public value class CaseDoubles(
    public val `value`: List<Double>,
  ) : SharesOrAmounts

  public object Serializer : KSerializer<SharesOrAmounts> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.SharesOrAmounts", PolymorphicKind.SEALED) {
      element("CaseShareList", ListSerializer(Share.serializer()).descriptor)
      element("CaseDoubles", ListSerializer(Double.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): SharesOrAmounts {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CaseShareList(json.decodeCase("SharesOrAmounts", "CaseShareList", ListSerializer(Share.serializer()), value))
        else -> when {
          !(first is JsonPrimitive && !first.isString && first.doubleOrNull != null) -> throw UnionSerializationException(value, "expected the first element to be a number")
          else -> when {
            value.all { it is JsonPrimitive && !it.isString && it.doubleOrNull != null && it.doubleOrNull in setOf(0.5, 1.0) } -> CaseShareList(json.decodeCase("SharesOrAmounts", "CaseShareList", ListSerializer(Share.serializer()), value))
            else -> CaseDoubles(json.decodeCase("SharesOrAmounts", "CaseDoubles", ListSerializer(Double.serializer()), value))
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: SharesOrAmounts) {
      when(value) {
        is CaseShareList -> encoder.encodeSerializableValue(ListSerializer(Share.serializer()), value.value)
        is CaseDoubles -> encoder.encodeSerializableValue(ListSerializer(Double.serializer()), value.value)
      }
    }
  }
}
