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

@Serializable(with = Event.Serializer::class)
public sealed interface Event {
  @Serializable
  @JvmInline
  public value class CaseTimed(
    public val `value`: Timed,
  ) : Event

  @Serializable
  @JvmInline
  public value class CaseLabeled(
    public val `value`: Labeled,
  ) : Event

  public object Serializer : KSerializer<Event> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.asked.Event", PolymorphicKind.SEALED) {
      element("CaseTimed", Timed.serializer().descriptor)
      element("CaseLabeled", Labeled.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Event {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when {
        admitsTimed(value, json, true) -> CaseTimed(json.decodeCase("Event", "CaseTimed", Timed.serializer(), value))
        admitsLabeled(value, json, true) -> CaseLabeled(json.decodeCase("Event", "CaseLabeled", Labeled.serializer(), value))
        admitsTimed(value, json, false) -> CaseTimed(json.decodeCase("Event", "CaseTimed", Timed.serializer(), value))
        admitsLabeled(value, json, false) -> CaseLabeled(json.decodeCase("Event", "CaseLabeled", Labeled.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a value that one of [CaseTimed, CaseLabeled] admits")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Event) {
      when(value) {
        is CaseTimed -> encoder.encodeSerializableValue(Timed.serializer(), value.value)
        is CaseLabeled -> encoder.encodeSerializableValue(Labeled.serializer(), value.value)
      }
    }
  }
}

internal fun admitsEvent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (value !is JsonObject) return false
  return when {
    admitsTimed(value, json, exact) -> true
    admitsLabeled(value, json, exact) -> true
    else -> false
  }
}
