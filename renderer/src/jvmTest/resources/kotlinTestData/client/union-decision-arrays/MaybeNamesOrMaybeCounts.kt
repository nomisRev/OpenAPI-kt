package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = MaybeNamesOrMaybeCounts.Serializer::class)
public sealed interface MaybeNamesOrMaybeCounts {
  @Serializable
  @JvmInline
  public value class CaseStrings(
    public val `value`: List<String?>,
  ) : MaybeNamesOrMaybeCounts

  @Serializable
  @JvmInline
  public value class CaseLongs(
    public val `value`: List<Long?>,
  ) : MaybeNamesOrMaybeCounts

  public object Serializer : KSerializer<MaybeNamesOrMaybeCounts> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.MaybeNamesOrMaybeCounts", PolymorphicKind.SEALED) {
      element("CaseStrings", ListSerializer(String.serializer().nullable).descriptor)
      element("CaseLongs", ListSerializer(Long.serializer().nullable).descriptor)
    }

    override fun deserialize(decoder: Decoder): MaybeNamesOrMaybeCounts {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull { it !is JsonNull }) {
        null -> CaseStrings(json.decodeCase("MaybeNamesOrMaybeCounts", "CaseStrings", ListSerializer(String.serializer().nullable), value))
        else -> when {
          first is JsonPrimitive && first.isString -> CaseStrings(json.decodeCase("MaybeNamesOrMaybeCounts", "CaseStrings", ListSerializer(String.serializer().nullable), value))
          first is JsonPrimitive && !first.isString && first.doubleOrNull != null -> CaseLongs(json.decodeCase("MaybeNamesOrMaybeCounts", "CaseLongs", ListSerializer(Long.serializer().nullable), value))
          else -> throw UnionSerializationException(value, "expected the first element that is not null to be a string or a number")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: MaybeNamesOrMaybeCounts) {
      when(value) {
        is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer().nullable), value.value)
        is CaseLongs -> encoder.encodeSerializableValue(ListSerializer(Long.serializer().nullable), value.value)
      }
    }
  }
}
