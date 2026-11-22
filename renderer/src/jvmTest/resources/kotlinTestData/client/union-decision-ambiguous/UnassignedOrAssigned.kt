package io.github.nomisrev.render.test.client.union.decision.ambiguous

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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

@Serializable(with = UnassignedOrAssigned.Serializer::class)
public sealed interface UnassignedOrAssigned {
  @Serializable
  @JvmInline
  public value class CaseUnassigned(
    public val `value`: Unassigned,
  ) : UnassignedOrAssigned

  @Serializable
  @JvmInline
  public value class CaseAssigned(
    public val `value`: Assigned,
  ) : UnassignedOrAssigned

  public object Serializer : KSerializer<UnassignedOrAssigned> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.ambiguous.UnassignedOrAssigned", PolymorphicKind.SEALED) {
      element("CaseUnassigned", Unassigned.serializer().descriptor)
      element("CaseAssigned", Assigned.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): UnassignedOrAssigned {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when {
        value["app"] is JsonNull -> CaseUnassigned(json.decodeCase("UnassignedOrAssigned", "CaseUnassigned", Unassigned.serializer(), value))
        else -> when {
          admitsAssigned(value, json, true) -> CaseAssigned(json.decodeCase("UnassignedOrAssigned", "CaseAssigned", Assigned.serializer(), value))
          admitsUnassigned(value, json, true) -> CaseUnassigned(json.decodeCase("UnassignedOrAssigned", "CaseUnassigned", Unassigned.serializer(), value))
          admitsAssigned(value, json, false) -> CaseAssigned(json.decodeCase("UnassignedOrAssigned", "CaseAssigned", Assigned.serializer(), value))
          admitsUnassigned(value, json, false) -> CaseUnassigned(json.decodeCase("UnassignedOrAssigned", "CaseUnassigned", Unassigned.serializer(), value))
          else -> CaseAssigned(json.decodeCase("UnassignedOrAssigned", "CaseAssigned", Assigned.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: UnassignedOrAssigned) {
      when(value) {
        is CaseUnassigned -> encoder.encodeSerializableValue(Unassigned.serializer(), value.value)
        is CaseAssigned -> encoder.encodeSerializableValue(Assigned.serializer(), value.value)
      }
    }
  }
}
