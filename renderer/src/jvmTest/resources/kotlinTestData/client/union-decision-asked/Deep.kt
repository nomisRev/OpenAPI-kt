package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable(with = Deep.Serializer::class)
public sealed interface Deep {
  @Serializable
  @JvmInline
  public value class CaseDeepA(
    public val `value`: DeepA,
  ) : Deep

  @Serializable
  @JvmInline
  public value class CaseDeepB(
    public val `value`: DeepB,
  ) : Deep

  public object Serializer : KSerializer<Deep> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.asked.Deep", PolymorphicKind.SEALED) {
      element("CaseDeepA", DeepA.serializer().descriptor)
      element("CaseDeepB", DeepB.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Deep {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when {
        admitsDeepA(value, json, true) -> CaseDeepA(json.decodeCase("Deep", "CaseDeepA", DeepA.serializer(), value))
        admitsDeepB(value, json, true) -> CaseDeepB(json.decodeCase("Deep", "CaseDeepB", DeepB.serializer(), value))
        admitsDeepA(value, json, false) -> CaseDeepA(json.decodeCase("Deep", "CaseDeepA", DeepA.serializer(), value))
        admitsDeepB(value, json, false) -> CaseDeepB(json.decodeCase("Deep", "CaseDeepB", DeepB.serializer(), value))
        else -> CaseDeepA(json.decodeCase("Deep", "CaseDeepA", DeepA.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: Deep) {
      when(value) {
        is CaseDeepA -> encoder.encodeSerializableValue(DeepA.serializer(), value.value)
        is CaseDeepB -> encoder.encodeSerializableValue(DeepB.serializer(), value.value)
      }
    }
  }
}

internal fun admitsDeep(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (value !is JsonObject) return false
  return when {
    admitsDeepA(value, json, exact) -> true
    admitsDeepB(value, json, exact) -> true
    else -> false
  }
}
