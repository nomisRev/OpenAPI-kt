package io.github.nomisrev.render.test.client.discriminator.without.mapping

import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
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
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
public data class Holder(
  public val member: DirectoryObjectRead,
  public val members: List<Object>,
  public val either: Either,
) {
  @Serializable(with = Either.Serializer::class)
  public sealed interface Either {
    @Serializable
    @JvmInline
    public value class CaseReport(
      public val `value`: Report,
    ) : Either

    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : Either

    public object Serializer : KSerializer<Either> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.client.discriminator.without.mapping.Holder.Either", PolymorphicKind.SEALED) {
        element("CaseReport", Report.serializer().descriptor)
        element("CaseString", String.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Either {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> json.attemptDeserialize(
            value,
            CaseString::class to { CaseString(decodeFromJsonElement(String.serializer(), it)) },
          )
          value is JsonObject -> json.attemptDeserialize(
            value,
            CaseReport::class to { CaseReport(decodeFromJsonElement(Report.serializer(), it)) },
          )
          else -> throw UnionSerializationException(value, emptyMap())
        }
      }

      override fun serialize(encoder: Encoder, `value`: Either) {
        when(value) {
          is CaseReport -> encoder.encodeSerializableValue(Report.serializer(), value.value)
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        }
      }
    }
  }
}
