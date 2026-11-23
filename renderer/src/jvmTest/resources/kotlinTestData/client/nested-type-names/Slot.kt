package io.github.nomisrev.render.test.client.nested.type.names

import kotlin.Int
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Slot(
  @SerialName("0")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val _0: Slot0? = null,
) {
  @Serializable(with = Slot0.Serializer::class)
  public sealed interface Slot0 {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : Slot0

    @Serializable
    @JvmInline
    public value class CaseInt(
      public val `value`: Int,
    ) : Slot0

    public object Serializer : KSerializer<Slot0> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.client.nested.type.names.Slot.Slot0", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseInt", Int.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Slot0 {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Slot.Slot0", "CaseString", String.serializer(), value))
          value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseInt(json.decodeCase("Slot.Slot0", "CaseInt", Int.serializer(), value))
          else -> throw UnionSerializationException(value, "expected a string or a number")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Slot0) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseInt -> encoder.encodeSerializableValue(Int.serializer(), value.value)
        }
      }
    }
  }
}
