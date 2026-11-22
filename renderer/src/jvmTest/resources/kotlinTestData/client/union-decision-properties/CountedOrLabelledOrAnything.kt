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

@Serializable(with = CountedOrLabelledOrAnything.Serializer::class)
public sealed interface CountedOrLabelledOrAnything {
  @Serializable
  @JvmInline
  public value class CaseCounted(
    public val `value`: Counted,
  ) : CountedOrLabelledOrAnything

  @Serializable
  @JvmInline
  public value class CaseLabelled(
    public val `value`: Labelled,
  ) : CountedOrLabelledOrAnything

  @Serializable
  @JvmInline
  public value class CaseJsonElement(
    public val `value`: JsonElement,
  ) : CountedOrLabelledOrAnything

  public object Serializer : KSerializer<CountedOrLabelledOrAnything> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.CountedOrLabelledOrAnything", PolymorphicKind.SEALED) {
      element("CaseCounted", Counted.serializer().descriptor)
      element("CaseLabelled", Labelled.serializer().descriptor)
      element("CaseJsonElement", JsonElement.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): CountedOrLabelledOrAnything {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonObject -> when (val amount = value["amount"]) {
          null -> when {
            admitsLabelled(value, json, true) -> CaseLabelled(json.decodeCase("CountedOrLabelledOrAnything", "CaseLabelled", Labelled.serializer(), value))
            admitsCounted(value, json, true) -> CaseCounted(json.decodeCase("CountedOrLabelledOrAnything", "CaseCounted", Counted.serializer(), value))
            admitsLabelled(value, json, false) -> CaseLabelled(json.decodeCase("CountedOrLabelledOrAnything", "CaseLabelled", Labelled.serializer(), value))
            admitsCounted(value, json, false) -> CaseCounted(json.decodeCase("CountedOrLabelledOrAnything", "CaseCounted", Counted.serializer(), value))
            else -> CaseJsonElement(json.decodeCase("CountedOrLabelledOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
          }
          else -> when {
            amount is JsonPrimitive && amount.isString -> when {
              admitsLabelled(value, json, false) -> CaseLabelled(json.decodeCase("CountedOrLabelledOrAnything", "CaseLabelled", Labelled.serializer(), value))
              else -> CaseJsonElement(json.decodeCase("CountedOrLabelledOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
            }
            amount is JsonPrimitive && !amount.isString && amount.doubleOrNull != null -> when {
              admitsCounted(value, json, false) -> CaseCounted(json.decodeCase("CountedOrLabelledOrAnything", "CaseCounted", Counted.serializer(), value))
              else -> CaseJsonElement(json.decodeCase("CountedOrLabelledOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
            }
            else -> when {
              admitsLabelled(value, json, true) -> CaseLabelled(json.decodeCase("CountedOrLabelledOrAnything", "CaseLabelled", Labelled.serializer(), value))
              admitsCounted(value, json, true) -> CaseCounted(json.decodeCase("CountedOrLabelledOrAnything", "CaseCounted", Counted.serializer(), value))
              admitsLabelled(value, json, false) -> CaseLabelled(json.decodeCase("CountedOrLabelledOrAnything", "CaseLabelled", Labelled.serializer(), value))
              admitsCounted(value, json, false) -> CaseCounted(json.decodeCase("CountedOrLabelledOrAnything", "CaseCounted", Counted.serializer(), value))
              else -> CaseJsonElement(json.decodeCase("CountedOrLabelledOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
            }
          }
        }
        else -> when {
          admitsLabelled(value, json, true) -> CaseLabelled(json.decodeCase("CountedOrLabelledOrAnything", "CaseLabelled", Labelled.serializer(), value))
          admitsCounted(value, json, true) -> CaseCounted(json.decodeCase("CountedOrLabelledOrAnything", "CaseCounted", Counted.serializer(), value))
          admitsLabelled(value, json, false) -> CaseLabelled(json.decodeCase("CountedOrLabelledOrAnything", "CaseLabelled", Labelled.serializer(), value))
          admitsCounted(value, json, false) -> CaseCounted(json.decodeCase("CountedOrLabelledOrAnything", "CaseCounted", Counted.serializer(), value))
          else -> CaseJsonElement(json.decodeCase("CountedOrLabelledOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: CountedOrLabelledOrAnything) {
      when(value) {
        is CaseCounted -> encoder.encodeSerializableValue(Counted.serializer(), value.value)
        is CaseLabelled -> encoder.encodeSerializableValue(Labelled.serializer(), value.value)
        is CaseJsonElement -> encoder.encodeSerializableValue(JsonElement.serializer(), value.value)
      }
    }
  }
}
