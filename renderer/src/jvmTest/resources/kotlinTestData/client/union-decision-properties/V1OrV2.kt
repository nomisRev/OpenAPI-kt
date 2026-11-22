package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.OptIn
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

@Serializable(with = V1OrV2.Serializer::class)
public sealed interface V1OrV2 {
  @Serializable
  @JvmInline
  public value class CaseV1(
    public val `value`: V1,
  ) : V1OrV2

  @Serializable
  @JvmInline
  public value class CaseV2(
    public val `value`: V2,
  ) : V1OrV2

  public object Serializer : KSerializer<V1OrV2> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.V1OrV2", PolymorphicKind.SEALED) {
      element("CaseV1", V1.serializer().descriptor)
      element("CaseV2", V2.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): V1OrV2 {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val version = value["version"]) {
        null -> throw UnionSerializationException(value, "expected the key 'version'")
        else -> when {
          !(version is JsonPrimitive && !version.isString && version.doubleOrNull != null) -> throw UnionSerializationException(value, "expected 'version' to be a number")
          else -> when (version.longOrNull) {
            1L -> CaseV1(json.decodeCase("V1OrV2", "CaseV1", V1.serializer(), value))
            2L, 3L -> CaseV2(json.decodeCase("V1OrV2", "CaseV2", V2.serializer(), value))
            else -> throw UnionSerializationException(value, "expected 'version' to be one of [1, 2, 3]")
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: V1OrV2) {
      when(value) {
        is CaseV1 -> encoder.encodeSerializableValue(V1.serializer(), value.value)
        is CaseV2 -> encoder.encodeSerializableValue(V2.serializer(), value.value)
      }
    }
  }
}
