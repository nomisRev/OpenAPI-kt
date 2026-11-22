package io.github.nomisrev.render.test.client.union.decision.tagged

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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Pet.Serializer::class)
public sealed interface Pet {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Cat(
    public val type: Type,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val name: String? = null,
  ) : Pet {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("cat")
      Cat("cat"),
      ;
    }
  }

  @Serializable
  public data class Barks(
    public val barks: Boolean,
  ) : Pet

  @Serializable
  public data class Sings(
    public val sings: Boolean,
  ) : Pet

  public object Serializer : KSerializer<Pet> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.tagged.Pet", PolymorphicKind.SEALED) {
      element("Cat", Cat.serializer().descriptor)
      element("Barks", Barks.serializer().descriptor)
      element("Sings", Sings.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Pet {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "cat" -> json.decodeCase("Pet", "Cat", Cat.serializer(), value)
        else -> when {
          "barks" in value -> when {
            admitsPet_Barks(value, json, true) -> json.decodeCase("Pet", "Barks", Barks.serializer(), value)
            admitsPet_Sings(value, json, true) -> json.decodeCase("Pet", "Sings", Sings.serializer(), value)
            admitsPet_Barks(value, json, false) -> json.decodeCase("Pet", "Barks", Barks.serializer(), value)
            admitsPet_Sings(value, json, false) -> json.decodeCase("Pet", "Sings", Sings.serializer(), value)
            else -> json.decodeCase("Pet", "Barks", Barks.serializer(), value)
          }
          "sings" in value -> when {
            admitsPet_Sings(value, json, true) -> json.decodeCase("Pet", "Sings", Sings.serializer(), value)
            admitsPet_Barks(value, json, true) -> json.decodeCase("Pet", "Barks", Barks.serializer(), value)
            admitsPet_Sings(value, json, false) -> json.decodeCase("Pet", "Sings", Sings.serializer(), value)
            admitsPet_Barks(value, json, false) -> json.decodeCase("Pet", "Barks", Barks.serializer(), value)
            else -> json.decodeCase("Pet", "Sings", Sings.serializer(), value)
          }
          else -> throw UnionSerializationException(value, "expected one of the keys [barks, sings]")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Pet) {
      when(value) {
        is Cat -> encoder.encodeSerializableValue(Cat.serializer(), value)
        is Barks -> encoder.encodeSerializableValue(Barks.serializer(), value)
        is Sings -> encoder.encodeSerializableValue(Sings.serializer(), value)
      }
    }
  }
}

internal fun admitsPet_Cat(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsPet_Cat_Type(property, json, exact) }
  && admitsOptional(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "name" -> true; else -> false } }

internal fun admitsPet_Cat_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Pet.Cat.Type.serializer().descriptor)

internal fun admitsPet_Barks(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["barks"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> key == "barks" }

internal fun admitsPet_Sings(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["sings"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> key == "sings" }
