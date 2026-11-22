package io.github.nomisrev.render.test.client.union.decision.tagged

import kotlin.Boolean
import kotlin.Double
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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Cargo.Serializer::class)
public sealed interface Cargo {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Crate(
    public val type: Type,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val label: String? = null,
  ) : Cargo {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("crate")
      Crate("crate"),
      ;
    }
  }

  @Serializable
  public data class CaseElse(
    public val weight: Double,
  ) : Cargo

  public object Serializer : KSerializer<Cargo> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.tagged.Cargo", PolymorphicKind.SEALED) {
      element("Crate", Crate.serializer().descriptor)
      element("CaseElse", CaseElse.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Cargo {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "crate" -> json.decodeCase("Cargo", "Crate", Crate.serializer(), value)
        else -> when {
          "type" !in value || admitsCargo_CaseElse(value, json, false) -> json.decodeCase("Cargo", "CaseElse", CaseElse.serializer(), value)
          else -> throw UnionSerializationException(value, "expected 'type' to be one of [crate]")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Cargo) {
      when(value) {
        is Crate -> encoder.encodeSerializableValue(Crate.serializer(), value)
        is CaseElse -> encoder.encodeSerializableValue(CaseElse.serializer(), value)
      }
    }
  }
}

internal fun admitsCargo_Crate(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsCargo_Crate_Type(property, json, exact) }
  && admitsOptional(value["label"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "label" -> true; else -> false } }

internal fun admitsCargo_Crate_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Cargo.Crate.Type.serializer().descriptor)

internal fun admitsCargo_CaseElse(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["weight"]) { property -> admitsDouble(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "weight" }
