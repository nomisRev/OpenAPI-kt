package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Double
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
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

@Serializable(with = ReadyToPay.Serializer::class)
public sealed interface ReadyToPay {
  public val websiteId: String

  @Serializable
  public data class Amount(
    override val websiteId: String,
    public val amount: Double,
  ) : ReadyToPay

  @Serializable
  public data class Items(
    override val websiteId: String,
    public val items: List<String>,
  ) : ReadyToPay

  public object Serializer : KSerializer<ReadyToPay> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.sibling.properties.ReadyToPay", PolymorphicKind.SEALED) {
      element("Amount", Amount.serializer().descriptor)
      element("Items", Items.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ReadyToPay {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "amount" in value -> json.decodeFromJsonElement(Amount.serializer(), value)
        "items" in value -> json.decodeFromJsonElement(Items.serializer(), value)
        else -> throw UnionSerializationException(value, "expected one of the keys [amount, items]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: ReadyToPay) {
      when(value) {
        is Amount -> encoder.encodeSerializableValue(Amount.serializer(), value)
        is Items -> encoder.encodeSerializableValue(Items.serializer(), value)
      }
    }
  }
}
