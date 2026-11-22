package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.OptIn
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = CardsOrBanks.Serializer::class)
public sealed interface CardsOrBanks {
  @Serializable
  @JvmInline
  public value class CaseCardList(
    public val `value`: List<Card>,
  ) : CardsOrBanks

  @Serializable
  @JvmInline
  public value class CaseBankList(
    public val `value`: List<Bank>,
  ) : CardsOrBanks

  public object Serializer : KSerializer<CardsOrBanks> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.arrays.CardsOrBanks", PolymorphicKind.SEALED) {
      element("CaseCardList", ListSerializer(Card.serializer()).descriptor)
      element("CaseBankList", ListSerializer(Bank.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): CardsOrBanks {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CaseCardList(json.decodeCase("CardsOrBanks", "CaseCardList", ListSerializer(Card.serializer()), value))
        else -> when {
          first !is JsonObject -> throw UnionSerializationException(value, "expected the first element to be an object")
          else -> when ((first["type"] as? JsonPrimitive)?.takeIf { it.isString }?.content) {
            "card" -> CaseCardList(json.decodeCase("CardsOrBanks", "CaseCardList", ListSerializer(Card.serializer()), value))
            "bank" -> CaseBankList(json.decodeCase("CardsOrBanks", "CaseBankList", ListSerializer(Bank.serializer()), value))
            else -> throw UnionSerializationException(value, "expected 'type' of the first element to be one of [card, bank]")
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: CardsOrBanks) {
      when(value) {
        is CaseCardList -> encoder.encodeSerializableValue(ListSerializer(Card.serializer()), value.value)
        is CaseBankList -> encoder.encodeSerializableValue(ListSerializer(Bank.serializer()), value.value)
      }
    }
  }
}
