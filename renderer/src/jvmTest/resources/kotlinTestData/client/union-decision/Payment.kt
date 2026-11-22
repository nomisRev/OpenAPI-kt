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
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Payment.Serializer::class)
public sealed interface Payment {
  @Serializable
  @JvmInline
  public value class CaseCard(
    public val `value`: Card,
  ) : Payment

  @Serializable
  @JvmInline
  public value class CaseBank(
    public val `value`: Bank,
  ) : Payment

  public object Serializer : KSerializer<Payment> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.Payment", PolymorphicKind.SEALED) {
      element("CaseCard", Card.serializer().descriptor)
      element("CaseBank", Bank.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Payment {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["method"] as? JsonPrimitive)?.takeIf { it.isString }?.content) {
        "card" -> CaseCard(json.decodeCase("Payment", "CaseCard", Card.serializer(), value))
        "bank" -> CaseBank(json.decodeCase("Payment", "CaseBank", Bank.serializer(), value))
        else -> throw UnionSerializationException(value, "expected 'method' to be one of [card, bank]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Payment) {
      when(value) {
        is CaseCard -> encoder.encodeSerializableValue(Card.serializer(), value.value)
        is CaseBank -> encoder.encodeSerializableValue(Bank.serializer(), value.value)
      }
    }
  }
}
