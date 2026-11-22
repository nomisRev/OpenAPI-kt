package io.github.nomisrev.render.test.client.union.decision.tagged

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Slot.Serializer::class)
public sealed interface Slot {
  @Serializable
  public data class Vacant(
    public val type: Type,
    public val since: String,
  ) : Slot {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("null")
      Null("null"),
      @SerialName("vacant")
      Vacant("vacant"),
      ;
    }
  }

  @Serializable
  public data class Unset(
    public val type: Type,
    public val reason: String,
  ) : Slot {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("null")
      Null("null"),
      @SerialName("unset")
      Unset("unset"),
      ;
    }
  }

  public object Serializer : KSerializer<Slot> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.tagged.Slot", PolymorphicKind.SEALED) {
      element("Vacant", Vacant.serializer().descriptor)
      element("Unset", Unset.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Slot {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "null" -> when {
          "since" in value -> when {
            admitsSlot_Vacant(value, json, true) -> json.decodeCase("Slot", "Vacant", Vacant.serializer(), value)
            admitsSlot_Unset(value, json, true) -> json.decodeCase("Slot", "Unset", Unset.serializer(), value)
            admitsSlot_Vacant(value, json, false) -> json.decodeCase("Slot", "Vacant", Vacant.serializer(), value)
            admitsSlot_Unset(value, json, false) -> json.decodeCase("Slot", "Unset", Unset.serializer(), value)
            else -> json.decodeCase("Slot", "Vacant", Vacant.serializer(), value)
          }
          "reason" in value -> when {
            admitsSlot_Unset(value, json, true) -> json.decodeCase("Slot", "Unset", Unset.serializer(), value)
            admitsSlot_Vacant(value, json, true) -> json.decodeCase("Slot", "Vacant", Vacant.serializer(), value)
            admitsSlot_Unset(value, json, false) -> json.decodeCase("Slot", "Unset", Unset.serializer(), value)
            admitsSlot_Vacant(value, json, false) -> json.decodeCase("Slot", "Vacant", Vacant.serializer(), value)
            else -> json.decodeCase("Slot", "Unset", Unset.serializer(), value)
          }
          else -> throw UnionSerializationException(value, "expected one of the keys [since, reason]")
        }
        "vacant" -> json.decodeCase("Slot", "Vacant", Vacant.serializer(), value)
        "unset" -> json.decodeCase("Slot", "Unset", Unset.serializer(), value)
        else -> throw UnionSerializationException(value, "expected 'type' to be one of [null, vacant, unset]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Slot) {
      when(value) {
        is Vacant -> encoder.encodeSerializableValue(Vacant.serializer(), value)
        is Unset -> encoder.encodeSerializableValue(Unset.serializer(), value)
      }
    }
  }
}

internal fun admitsSlot_Vacant(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsSlot_Vacant_Type(property, json, exact) }
  && admitsRequired(value["since"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "since" -> true; else -> false } }

internal fun admitsSlot_Vacant_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Slot.Vacant.Type.serializer().descriptor)

internal fun admitsSlot_Unset(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsSlot_Unset_Type(property, json, exact) }
  && admitsRequired(value["reason"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "reason" -> true; else -> false } }

internal fun admitsSlot_Unset_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Slot.Unset.Type.serializer().descriptor)
