package io.github.nomisrev.render.test.client.union.decision.free.form

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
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

@Serializable(with = Parcel.Serializer::class)
public sealed interface Parcel {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Crate(
    public val type: Type,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val label: String? = null,
  ) : Parcel {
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
  @JvmInline
  public value class CaseJsonObject(
    public val `value`: JsonObject,
  ) : Parcel

  public object Serializer : KSerializer<Parcel> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.free.form.Parcel", PolymorphicKind.SEALED) {
      element("Crate", Crate.serializer().descriptor)
      element("CaseJsonObject", JsonObject.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Parcel {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "crate" -> when {
          admitsParcel_Crate(value, json, false) -> json.decodeCase("Parcel", "Crate", Crate.serializer(), value)
          else -> CaseJsonObject(json.decodeCase("Parcel", "CaseJsonObject", JsonObject.serializer(), value))
        }
        else -> CaseJsonObject(json.decodeCase("Parcel", "CaseJsonObject", JsonObject.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: Parcel) {
      when(value) {
        is Crate -> encoder.encodeSerializableValue(Crate.serializer(), value)
        is CaseJsonObject -> encoder.encodeSerializableValue(JsonObject.serializer(), value.value)
      }
    }
  }
}

internal fun admitsParcel(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (value !is JsonObject) return false
  return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
    "crate" -> when {
      admitsParcel_Crate(value, json, exact) -> true
      else -> value is JsonObject
    }
    else -> value is JsonObject
  }
}

internal fun admitsParcel_Crate(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsParcel_Crate_Type(property, json, exact) }
  && admitsOptional(value["label"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "label" -> true; else -> false } }

internal fun admitsParcel_Crate_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Parcel.Crate.Type.serializer().descriptor)
