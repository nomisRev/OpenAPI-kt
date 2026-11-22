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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

@Serializable(with = AssignedOrUnassigned.Serializer::class)
public sealed interface AssignedOrUnassigned {
  @Serializable
  @JvmInline
  public value class CaseAssigned(
    public val `value`: Assigned,
  ) : AssignedOrUnassigned

  @Serializable
  @JvmInline
  public value class CaseUnassigned(
    public val `value`: Unassigned,
  ) : AssignedOrUnassigned

  public object Serializer : KSerializer<AssignedOrUnassigned> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.AssignedOrUnassigned", PolymorphicKind.SEALED) {
      element("CaseAssigned", Assigned.serializer().descriptor)
      element("CaseUnassigned", Unassigned.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): AssignedOrUnassigned {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when {
        value["app"] is JsonNull -> CaseUnassigned(json.decodeCase("AssignedOrUnassigned", "CaseUnassigned", Unassigned.serializer(), value))
        else -> when {
          admitsAssigned(value, json, true) -> CaseAssigned(json.decodeCase("AssignedOrUnassigned", "CaseAssigned", Assigned.serializer(), value))
          admitsUnassigned(value, json, true) -> CaseUnassigned(json.decodeCase("AssignedOrUnassigned", "CaseUnassigned", Unassigned.serializer(), value))
          admitsAssigned(value, json, false) -> CaseAssigned(json.decodeCase("AssignedOrUnassigned", "CaseAssigned", Assigned.serializer(), value))
          admitsUnassigned(value, json, false) -> CaseUnassigned(json.decodeCase("AssignedOrUnassigned", "CaseUnassigned", Unassigned.serializer(), value))
          else -> CaseAssigned(json.decodeCase("AssignedOrUnassigned", "CaseAssigned", Assigned.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: AssignedOrUnassigned) {
      when(value) {
        is CaseAssigned -> encoder.encodeSerializableValue(Assigned.serializer(), value.value)
        is CaseUnassigned -> encoder.encodeSerializableValue(Unassigned.serializer(), value.value)
      }
    }
  }
}
