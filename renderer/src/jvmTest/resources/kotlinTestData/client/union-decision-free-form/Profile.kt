package io.github.nomisrev.render.test.client.union.decision.free.form

import kotlin.Boolean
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable(with = Profile.Serializer::class)
public sealed interface Profile {
  @Serializable
  @JvmInline
  public value class CaseBio(
    public val `value`: Bio,
  ) : Profile

  @Serializable
  @JvmInline
  public value class CaseJsonObject(
    public val `value`: JsonObject,
  ) : Profile

  public object Serializer : KSerializer<Profile> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.free.form.Profile", PolymorphicKind.SEALED) {
      element("CaseBio", Bio.serializer().descriptor)
      element("CaseJsonObject", JsonObject.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Profile {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        else -> when {
          admitsBio(value, json, false) -> CaseBio(json.decodeCase("Profile", "CaseBio", Bio.serializer(), value))
          else -> CaseJsonObject(json.decodeCase("Profile", "CaseJsonObject", JsonObject.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Profile) {
      when(value) {
        is CaseBio -> encoder.encodeSerializableValue(Bio.serializer(), value.value)
        is CaseJsonObject -> encoder.encodeSerializableValue(JsonObject.serializer(), value.value)
      }
    }
  }
}

internal fun admitsProfile(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value !is JsonObject -> false
  else -> when {
    admitsBio(value, json, exact) -> true
    else -> value is JsonObject
  }
}
