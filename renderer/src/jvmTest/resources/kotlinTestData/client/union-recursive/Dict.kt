package io.github.nomisrev.render.test.client.union.recursive

import kotlin.OptIn
import kotlin.String
import kotlin.collections.Map
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Dict.Serializer::class)
public sealed interface Dict {
  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : Dict

  @Serializable
  @JvmInline
  public value class CaseDictListMap(
    public val `value`: Map<String, Dict>,
  ) : Dict

  public object Serializer : KSerializer<Dict> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.recursive.Dict", PolymorphicKind.SEALED) {
      element("CaseString", String.serializer().descriptor)
      element("CaseDictListMap", deferredDescriptor { MapSerializer(String.serializer(), Dict.serializer()).descriptor })
    }

    override fun deserialize(decoder: Decoder): Dict {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Dict", "CaseString", String.serializer(), value))
        value is JsonObject -> CaseDictListMap(json.decodeCase("Dict", "CaseDictListMap", MapSerializer(String.serializer(), Dict.serializer()), value))
        else -> throw UnionSerializationException(value, "expected a string or an object")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Dict) {
      when(value) {
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        is CaseDictListMap -> encoder.encodeSerializableValue(MapSerializer(String.serializer(), Dict.serializer()), value.value)
      }
    }
  }
}
