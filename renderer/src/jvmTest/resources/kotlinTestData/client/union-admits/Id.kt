package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = Id.Serializer::class)
public sealed interface Id {
  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : Id

  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : Id

  public object Serializer : KSerializer<Id> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.Id", PolymorphicKind.SEALED) {
      element("CaseString", String.serializer().descriptor)
      element("CaseLong", Long.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Id {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Id", "CaseString", String.serializer(), value))
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("Id", "CaseLong", Long.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a string or a number")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Id) {
      when(value) {
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
      }
    }
  }
}

internal fun admitsId(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> admitsLong(value, exact)
  else -> false
}
