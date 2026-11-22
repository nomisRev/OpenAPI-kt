package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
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
import kotlinx.serialization.json.JsonObject

@Serializable(with = Rates.Serializer::class)
public sealed interface Rates {
  public val rateOptions: RateOptions?

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ShipmentIdRequest(
    @SerialName("rate_options")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val rateOptions: RateOptions? = null,
    @SerialName("shipment_id")
    public val shipmentId: String,
  ) : Rates

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ShipmentRequest(
    @SerialName("rate_options")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val rateOptions: RateOptions? = null,
    public val shipment: String,
  ) : Rates

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class RateOptions(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val carrier: String? = null,
  )

  public object Serializer : KSerializer<Rates> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.sibling.properties.Rates", PolymorphicKind.SEALED) {
      element("ShipmentIdRequest", ShipmentIdRequest.serializer().descriptor)
      element("ShipmentRequest", ShipmentRequest.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Rates {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "shipment_id" in value -> when {
          admitsRates_ShipmentIdRequest(value, json, true) -> json.decodeCase("Rates", "ShipmentIdRequest", ShipmentIdRequest.serializer(), value)
          admitsRates_ShipmentRequest(value, json, true) -> json.decodeCase("Rates", "ShipmentRequest", ShipmentRequest.serializer(), value)
          admitsRates_ShipmentIdRequest(value, json, false) -> json.decodeCase("Rates", "ShipmentIdRequest", ShipmentIdRequest.serializer(), value)
          admitsRates_ShipmentRequest(value, json, false) -> json.decodeCase("Rates", "ShipmentRequest", ShipmentRequest.serializer(), value)
          else -> json.decodeCase("Rates", "ShipmentIdRequest", ShipmentIdRequest.serializer(), value)
        }
        "shipment" in value -> when {
          admitsRates_ShipmentRequest(value, json, true) -> json.decodeCase("Rates", "ShipmentRequest", ShipmentRequest.serializer(), value)
          admitsRates_ShipmentIdRequest(value, json, true) -> json.decodeCase("Rates", "ShipmentIdRequest", ShipmentIdRequest.serializer(), value)
          admitsRates_ShipmentRequest(value, json, false) -> json.decodeCase("Rates", "ShipmentRequest", ShipmentRequest.serializer(), value)
          admitsRates_ShipmentIdRequest(value, json, false) -> json.decodeCase("Rates", "ShipmentIdRequest", ShipmentIdRequest.serializer(), value)
          else -> json.decodeCase("Rates", "ShipmentRequest", ShipmentRequest.serializer(), value)
        }
        else -> throw UnionSerializationException(value, "expected one of the keys [shipment_id, shipment]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Rates) {
      when(value) {
        is ShipmentIdRequest -> encoder.encodeSerializableValue(ShipmentIdRequest.serializer(), value)
        is ShipmentRequest -> encoder.encodeSerializableValue(ShipmentRequest.serializer(), value)
      }
    }
  }
}

internal fun admitsRates_ShipmentIdRequest(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["rate_options"]) { property -> admitsRates_RateOptions(property, json, exact) }
  && admitsRequired(value["shipment_id"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "rate_options", "shipment_id" -> true; else -> false } }

internal fun admitsRates_ShipmentRequest(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["rate_options"]) { property -> admitsRates_RateOptions(property, json, exact) }
  && admitsRequired(value["shipment"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "rate_options", "shipment" -> true; else -> false } }

internal fun admitsRates_RateOptions(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["carrier"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "carrier" }
