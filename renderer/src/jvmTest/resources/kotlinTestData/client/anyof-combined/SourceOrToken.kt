package io.github.nomisrev.render.test.client.anyof.combined

import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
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

@Serializable(with = SourceOrToken.Serializer::class)
public sealed interface SourceOrToken {
  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : SourceOrToken

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class NumberAndIban(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val number: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val iban: String? = null,
  ) : SourceOrToken

  public object Serializer : KSerializer<SourceOrToken> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.anyof.combined.SourceOrToken", PolymorphicKind.SEALED) {
      element("CaseString", String.serializer().descriptor)
      element("NumberAndIban", NumberAndIban.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): SourceOrToken {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("SourceOrToken", "CaseString", String.serializer(), value))
        value is JsonObject -> json.decodeCase("SourceOrToken", "NumberAndIban", NumberAndIban.serializer(), value)
        else -> throw UnionSerializationException(value, "expected a string or an object")
      }
    }

    override fun serialize(encoder: Encoder, `value`: SourceOrToken) {
      when(value) {
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        is NumberAndIban -> encoder.encodeSerializableValue(NumberAndIban.serializer(), value)
      }
    }
  }
}
