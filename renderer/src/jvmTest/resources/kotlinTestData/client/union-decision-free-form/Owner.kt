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

@Serializable(with = Owner.Serializer::class)
public sealed interface Owner {
  @Serializable
  @JvmInline
  public value class CaseUser(
    public val `value`: User,
  ) : Owner

  @Serializable
  @JvmInline
  public value class CaseJsonObject(
    public val `value`: JsonObject,
  ) : Owner

  public object Serializer : KSerializer<Owner> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.free.form.Owner", PolymorphicKind.SEALED) {
      element("CaseUser", User.serializer().descriptor)
      element("CaseJsonObject", JsonObject.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Owner {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        else -> when {
          admitsUser(value, json, false) -> CaseUser(json.decodeCase("Owner", "CaseUser", User.serializer(), value))
          else -> CaseJsonObject(json.decodeCase("Owner", "CaseJsonObject", JsonObject.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Owner) {
      when(value) {
        is CaseUser -> encoder.encodeSerializableValue(User.serializer(), value.value)
        is CaseJsonObject -> encoder.encodeSerializableValue(JsonObject.serializer(), value.value)
      }
    }
  }
}

internal fun admitsOwner(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value !is JsonObject -> false
  else -> when {
    admitsUser(value, json, exact) -> true
    else -> value is JsonObject
  }
}
