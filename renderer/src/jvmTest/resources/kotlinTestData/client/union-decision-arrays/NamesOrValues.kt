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

@Serializable(with = NamesOrValues.Serializer::class)
public sealed interface NamesOrValues {
  @Serializable
  @JvmInline
  public value class CaseStrings(
    public val `value`: List<String>,
  ) : NamesOrValues

  @Serializable
  @JvmInline
  public value class CaseJsonElements(
    public val `value`: JsonArray,
  ) : NamesOrValues

  public object Serializer : KSerializer<NamesOrValues> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.NamesOrValues", PolymorphicKind.SEALED) {
      element("CaseStrings", ListSerializer(String.serializer()).descriptor)
      element("CaseJsonElements", JsonArray.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): NamesOrValues {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when {
        value.all { it is JsonPrimitive && it.isString } -> CaseStrings(json.decodeCase("NamesOrValues", "CaseStrings", ListSerializer(String.serializer()), value))
        else -> CaseJsonElements(json.decodeCase("NamesOrValues", "CaseJsonElements", JsonArray.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: NamesOrValues) {
      when(value) {
        is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
        is CaseJsonElements -> encoder.encodeSerializableValue(JsonArray.serializer(), value.value)
      }
    }
  }
}
