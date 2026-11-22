package io.github.nomisrev.render.test.union.discriminated.tagged.custom.partial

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

@Serializable(with = Pet.Serializer::class)
public sealed interface Pet {
  @Serializable
  public data class Cat(
    public val type: Type,
    public val name: String,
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

  public object Serializer : KSerializer<Pet> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.union.discriminated.tagged.custom.partial.Pet", PolymorphicKind.SEALED) {
      element("Cat", Cat.serializer().descriptor)
      element("Barks", Barks.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Pet {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "cat" -> json.decodeCase("Pet", "Cat", Cat.serializer(), value)
        else -> when {
          "type" !in value || admitsPet_Barks(value, json, false) -> json.decodeCase("Pet", "Barks", Barks.serializer(), value)
          else -> throw UnionSerializationException(value, "expected 'type' to be one of [cat]")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Pet) {
      when(value) {
        is Cat -> encoder.encodeSerializableValue(Cat.serializer(), value)
        is Barks -> encoder.encodeSerializableValue(Barks.serializer(), value)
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
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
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
