package io.github.nomisrev.render.test.client.union.decision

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

@Serializable(with = Event.Serializer::class)
public sealed interface Event {
  @Serializable
  @JvmInline
  public value class CaseLabeled(
    public val `value`: Labeled,
  ) : Event

  @Serializable
  @JvmInline
  public value class CaseUnlabeled(
    public val `value`: Unlabeled,
  ) : Event

  @Serializable
  @JvmInline
  public value class CaseAssigned(
    public val `value`: Assigned,
  ) : Event

  public object Serializer : KSerializer<Event> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.Event", PolymorphicKind.SEALED) {
      element("CaseLabeled", Labeled.serializer().descriptor)
      element("CaseUnlabeled", Unlabeled.serializer().descriptor)
      element("CaseAssigned", Assigned.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Event {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      fun admitted(): Event? = when {
        admitsLabeled(value, json) -> CaseLabeled(json.decodeCase("Event", "CaseLabeled", Labeled.serializer(), value))
        admitsUnlabeled(value, json) -> CaseUnlabeled(json.decodeCase("Event", "CaseUnlabeled", Unlabeled.serializer(), value))
        admitsAssigned(value, json) -> CaseAssigned(json.decodeCase("Event", "CaseAssigned", Assigned.serializer(), value))
        else -> null
      }
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "label" in value -> when {
          "color" in value -> when {
            admitsLabeled(value, json) -> CaseLabeled(json.decodeCase("Event", "CaseLabeled", Labeled.serializer(), value))
            else -> admitted() ?: CaseLabeled(json.decodeCase("Event", "CaseLabeled", Labeled.serializer(), value))
          }
          "by" in value -> when {
            admitsUnlabeled(value, json) -> CaseUnlabeled(json.decodeCase("Event", "CaseUnlabeled", Unlabeled.serializer(), value))
            else -> admitted() ?: CaseUnlabeled(json.decodeCase("Event", "CaseUnlabeled", Unlabeled.serializer(), value))
          }
          else -> throw UnionSerializationException(value, "expected one of the keys [color, by]")
        }
        "assignee" in value -> when {
          admitsAssigned(value, json) -> CaseAssigned(json.decodeCase("Event", "CaseAssigned", Assigned.serializer(), value))
          else -> admitted() ?: CaseAssigned(json.decodeCase("Event", "CaseAssigned", Assigned.serializer(), value))
        }
        else -> throw UnionSerializationException(value, "expected one of the keys [label, assignee]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Event) {
      when(value) {
        is CaseLabeled -> encoder.encodeSerializableValue(Labeled.serializer(), value.value)
        is CaseUnlabeled -> encoder.encodeSerializableValue(Unlabeled.serializer(), value.value)
        is CaseAssigned -> encoder.encodeSerializableValue(Assigned.serializer(), value.value)
      }
    }
  }
}
