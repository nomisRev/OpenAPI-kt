package io.openai.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = ModelIdsResponses.Serializer::class)
public sealed interface ModelIdsResponses {
  @Serializable
  @JvmInline
  public value class CaseModelIdsShared(
    public val `value`: ModelIdsShared,
  ) : ModelIdsResponses

  @Serializable
  public enum class ResponsesOnlyModel(
    public val `value`: String,
  ) : ModelIdsResponses {
    @SerialName("o1-pro")
    O1Pro("o1-pro"),
    @SerialName("o1-pro-2025-03-19")
    O1Pro20250319("o1-pro-2025-03-19"),
    @SerialName("o3-pro")
    O3Pro("o3-pro"),
    @SerialName("o3-pro-2025-06-10")
    O3Pro20250610("o3-pro-2025-06-10"),
    @SerialName("o3-deep-research")
    O3DeepResearch("o3-deep-research"),
    @SerialName("o3-deep-research-2025-06-26")
    O3DeepResearch20250626("o3-deep-research-2025-06-26"),
    @SerialName("o4-mini-deep-research")
    O4MiniDeepResearch("o4-mini-deep-research"),
    @SerialName("o4-mini-deep-research-2025-06-26")
    O4MiniDeepResearch20250626("o4-mini-deep-research-2025-06-26"),
    @SerialName("computer-use-preview")
    ComputerUsePreview("computer-use-preview"),
    @SerialName("computer-use-preview-2025-03-11")
    ComputerUsePreview20250311("computer-use-preview-2025-03-11"),
    @SerialName("gpt-5-codex")
    Gpt5Codex("gpt-5-codex"),
    @SerialName("gpt-5-pro")
    Gpt5Pro("gpt-5-pro"),
    @SerialName("gpt-5-pro-2025-10-06")
    Gpt5Pro20251006("gpt-5-pro-2025-10-06"),
    @SerialName("gpt-5.1-codex-max")
    Gpt51CodexMax("gpt-5.1-codex-max"),
    ;
  }

  public object Serializer : KSerializer<ModelIdsResponses> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.openai.model.ModelIdsResponses", PolymorphicKind.SEALED) {
      element("CaseModelIdsShared", ModelIdsShared.serializer().descriptor)
      element("ResponsesOnlyModel", ResponsesOnlyModel.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ModelIdsResponses {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
      return when (value.content) {
        "o1-pro", "o1-pro-2025-03-19", "o3-pro", "o3-pro-2025-06-10", "o3-deep-research", "o3-deep-research-2025-06-26", "o4-mini-deep-research", "o4-mini-deep-research-2025-06-26", "computer-use-preview", "computer-use-preview-2025-03-11", "gpt-5-codex", "gpt-5-pro", "gpt-5-pro-2025-10-06", "gpt-5.1-codex-max" -> json.decodeCase("ModelIdsResponses", "ResponsesOnlyModel", ResponsesOnlyModel.serializer(), value)
        else -> CaseModelIdsShared(json.decodeCase("ModelIdsResponses", "CaseModelIdsShared", ModelIdsShared.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: ModelIdsResponses) {
      when(value) {
        is CaseModelIdsShared -> encoder.encodeSerializableValue(ModelIdsShared.serializer(), value.value)
        is ResponsesOnlyModel -> encoder.encodeSerializableValue(ResponsesOnlyModel.serializer(), value)
      }
    }
  }
}

internal fun admitsModelIdsResponses(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (!(value is JsonPrimitive && value.isString)) return false
  return when (value.content) {
    "o1-pro", "o1-pro-2025-03-19", "o3-pro", "o3-pro-2025-06-10", "o3-deep-research", "o3-deep-research-2025-06-26", "o4-mini-deep-research", "o4-mini-deep-research-2025-06-26", "computer-use-preview", "computer-use-preview-2025-03-11", "gpt-5-codex", "gpt-5-pro", "gpt-5-pro-2025-10-06", "gpt-5.1-codex-max" -> admitsModelIdsResponses_ResponsesOnlyModel(value, json, exact)
    else -> admitsModelIdsShared(value, json, exact)
  }
}

internal fun admitsModelIdsResponses_ResponsesOnlyModel(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ModelIdsResponses.ResponsesOnlyModel.serializer().descriptor)
