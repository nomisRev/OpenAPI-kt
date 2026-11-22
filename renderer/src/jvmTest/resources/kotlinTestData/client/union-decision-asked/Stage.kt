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

@Serializable(with = Stage.Serializer::class)
public sealed interface Stage {
  @Serializable
  @JvmInline
  public value class CaseDraft(
    public val `value`: Draft,
  ) : Stage

  @Serializable
  @JvmInline
  public value class CaseFinal(
    public val `value`: Final,
  ) : Stage

  public object Serializer : KSerializer<Stage> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.asked.Stage", PolymorphicKind.SEALED) {
      element("CaseDraft", Draft.serializer().descriptor)
      element("CaseFinal", Final.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Stage {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when {
        admitsDraft(value, json, true) -> CaseDraft(json.decodeCase("Stage", "CaseDraft", Draft.serializer(), value))
        admitsFinal(value, json, true) -> CaseFinal(json.decodeCase("Stage", "CaseFinal", Final.serializer(), value))
        admitsDraft(value, json, false) -> CaseDraft(json.decodeCase("Stage", "CaseDraft", Draft.serializer(), value))
        admitsFinal(value, json, false) -> CaseFinal(json.decodeCase("Stage", "CaseFinal", Final.serializer(), value))
        else -> CaseDraft(json.decodeCase("Stage", "CaseDraft", Draft.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: Stage) {
      when(value) {
        is CaseDraft -> encoder.encodeSerializableValue(Draft.serializer(), value.value)
        is CaseFinal -> encoder.encodeSerializableValue(Final.serializer(), value.value)
      }
    }
  }
}

internal fun admitsStage(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (value !is JsonObject) return false
  return when {
    admitsDraft(value, json, exact) -> true
    admitsFinal(value, json, exact) -> true
    else -> false
  }
}
