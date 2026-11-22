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

@Serializable(with = NamesOrAnything.Serializer::class)
public sealed interface NamesOrAnything {
  @Serializable
  @JvmInline
  public value class CaseStrings(
    public val `value`: List<String>,
  ) : NamesOrAnything

  @Serializable
  @JvmInline
  public value class CaseJsonElement(
    public val `value`: JsonElement,
  ) : NamesOrAnything

  public object Serializer : KSerializer<NamesOrAnything> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.NamesOrAnything", PolymorphicKind.SEALED) {
      element("CaseStrings", ListSerializer(String.serializer()).descriptor)
      element("CaseJsonElement", JsonElement.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): NamesOrAnything {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonArray -> when {
          (value as? JsonArray)?.all { item -> admitsString(item, json, false) } == true -> CaseStrings(json.decodeCase("NamesOrAnything", "CaseStrings", ListSerializer(String.serializer()), value))
          else -> CaseJsonElement(json.decodeCase("NamesOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
        }
        else -> when {
          (value as? JsonArray)?.all { item -> admitsString(item, json, false) } == true -> CaseStrings(json.decodeCase("NamesOrAnything", "CaseStrings", ListSerializer(String.serializer()), value))
          else -> CaseJsonElement(json.decodeCase("NamesOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: NamesOrAnything) {
      when(value) {
        is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
        is CaseJsonElement -> encoder.encodeSerializableValue(JsonElement.serializer(), value.value)
      }
    }
  }
}
