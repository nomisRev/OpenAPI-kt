package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Boolean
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
import kotlinx.serialization.json.booleanOrNull

@Serializable(with = FlagsOrBits.Serializer::class)
public sealed interface FlagsOrBits {
  @Serializable
  @JvmInline
  public value class CaseFlagList(
    public val `value`: List<Flag>,
  ) : FlagsOrBits

  @Serializable
  @JvmInline
  public value class CaseBooleans(
    public val `value`: List<Boolean>,
  ) : FlagsOrBits

  public object Serializer : KSerializer<FlagsOrBits> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.FlagsOrBits", PolymorphicKind.SEALED) {
      element("CaseFlagList", ListSerializer(Flag.serializer()).descriptor)
      element("CaseBooleans", ListSerializer(Boolean.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): FlagsOrBits {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CaseFlagList(json.decodeCase("FlagsOrBits", "CaseFlagList", ListSerializer(Flag.serializer()), value))
        else -> when {
          !(first is JsonPrimitive && !first.isString && first.booleanOrNull != null) -> throw UnionSerializationException(value, "expected the first element to be a boolean")
          else -> when {
            value.all { it is JsonPrimitive && !it.isString && it.booleanOrNull != null && it.booleanOrNull in setOf(true) } -> CaseFlagList(json.decodeCase("FlagsOrBits", "CaseFlagList", ListSerializer(Flag.serializer()), value))
            else -> CaseBooleans(json.decodeCase("FlagsOrBits", "CaseBooleans", ListSerializer(Boolean.serializer()), value))
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: FlagsOrBits) {
      when(value) {
        is CaseFlagList -> encoder.encodeSerializableValue(ListSerializer(Flag.serializer()), value.value)
        is CaseBooleans -> encoder.encodeSerializableValue(ListSerializer(Boolean.serializer()), value.value)
      }
    }
  }
}
