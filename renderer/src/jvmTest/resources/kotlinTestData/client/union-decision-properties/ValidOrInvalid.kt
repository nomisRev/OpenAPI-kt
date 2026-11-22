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
import kotlinx.serialization.json.booleanOrNull

@Serializable(with = ValidOrInvalid.Serializer::class)
public sealed interface ValidOrInvalid {
  @Serializable
  @JvmInline
  public value class CaseValid(
    public val `value`: Valid,
  ) : ValidOrInvalid

  @Serializable
  @JvmInline
  public value class CaseInvalid(
    public val `value`: Invalid,
  ) : ValidOrInvalid

  public object Serializer : KSerializer<ValidOrInvalid> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.ValidOrInvalid", PolymorphicKind.SEALED) {
      element("CaseValid", Valid.serializer().descriptor)
      element("CaseInvalid", Invalid.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ValidOrInvalid {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val valid = value["valid"]) {
        null -> throw UnionSerializationException(value, "expected the key 'valid'")
        else -> when {
          !(valid is JsonPrimitive && !valid.isString && valid.booleanOrNull != null) -> throw UnionSerializationException(value, "expected 'valid' to be a boolean")
          else -> when (valid.booleanOrNull) {
            true -> CaseValid(json.decodeCase("ValidOrInvalid", "CaseValid", Valid.serializer(), value))
            false -> CaseInvalid(json.decodeCase("ValidOrInvalid", "CaseInvalid", Invalid.serializer(), value))
            else -> throw UnionSerializationException(value, "expected 'valid' to be one of [true, false]")
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: ValidOrInvalid) {
      when(value) {
        is CaseValid -> encoder.encodeSerializableValue(Valid.serializer(), value.value)
        is CaseInvalid -> encoder.encodeSerializableValue(Invalid.serializer(), value.value)
      }
    }
  }
}
