package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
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

@Serializable(with = Notice.Serializer::class)
public sealed interface Notice {
  public val id: String

  public val sent: Boolean?

  @Serializable
  @JvmInline
  public value class CaseEmail(
    public val `value`: Email,
  ) : Notice {
    override val id: String
      get() = value.id

    override val sent: Boolean?
      get() = value.sent
  }

  @Serializable
  @JvmInline
  public value class CaseSms(
    public val `value`: Sms,
  ) : Notice {
    override val id: String
      get() = value.id

    override val sent: Boolean
      get() = value.sent
  }

  public object Serializer : KSerializer<Notice> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.sibling.properties.Notice", PolymorphicKind.SEALED) {
      element("CaseEmail", Email.serializer().descriptor)
      element("CaseSms", Sms.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Notice {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "address" in value -> when {
          admitsEmail(value, json, true) -> CaseEmail(json.decodeCase("Notice", "CaseEmail", Email.serializer(), value))
          admitsSms(value, json, true) -> CaseSms(json.decodeCase("Notice", "CaseSms", Sms.serializer(), value))
          admitsEmail(value, json, false) -> CaseEmail(json.decodeCase("Notice", "CaseEmail", Email.serializer(), value))
          admitsSms(value, json, false) -> CaseSms(json.decodeCase("Notice", "CaseSms", Sms.serializer(), value))
          else -> CaseEmail(json.decodeCase("Notice", "CaseEmail", Email.serializer(), value))
        }
        "number" in value -> when {
          admitsSms(value, json, true) -> CaseSms(json.decodeCase("Notice", "CaseSms", Sms.serializer(), value))
          admitsEmail(value, json, true) -> CaseEmail(json.decodeCase("Notice", "CaseEmail", Email.serializer(), value))
          admitsSms(value, json, false) -> CaseSms(json.decodeCase("Notice", "CaseSms", Sms.serializer(), value))
          admitsEmail(value, json, false) -> CaseEmail(json.decodeCase("Notice", "CaseEmail", Email.serializer(), value))
          else -> CaseSms(json.decodeCase("Notice", "CaseSms", Sms.serializer(), value))
        }
        else -> throw UnionSerializationException(value, "expected one of the keys [address, number]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Notice) {
      when(value) {
        is CaseEmail -> encoder.encodeSerializableValue(Email.serializer(), value.value)
        is CaseSms -> encoder.encodeSerializableValue(Sms.serializer(), value.value)
      }
    }
  }
}
