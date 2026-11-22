package io.github.nomisrev.render.test.client.union.decision.write.only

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

@Serializable(with = CredentialRead.Serializer::class)
public sealed interface CredentialRead {
  @Serializable
  @JvmInline
  public value class CasePasswordRead(
    public val `value`: PasswordRead,
  ) : CredentialRead

  @Serializable
  @JvmInline
  public value class CaseToken(
    public val `value`: Token,
  ) : CredentialRead

  public object Serializer : KSerializer<CredentialRead> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.write.only.CredentialRead", PolymorphicKind.SEALED) {
      element("CasePasswordRead", PasswordRead.serializer().descriptor)
      element("CaseToken", Token.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): CredentialRead {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "login" in value -> when {
          admitsPasswordRead(value, json, true) -> CasePasswordRead(json.decodeCase("CredentialRead", "CasePasswordRead", PasswordRead.serializer(), value))
          admitsToken(value, json, true) -> CaseToken(json.decodeCase("CredentialRead", "CaseToken", Token.serializer(), value))
          admitsPasswordRead(value, json, false) -> CasePasswordRead(json.decodeCase("CredentialRead", "CasePasswordRead", PasswordRead.serializer(), value))
          admitsToken(value, json, false) -> CaseToken(json.decodeCase("CredentialRead", "CaseToken", Token.serializer(), value))
          else -> CasePasswordRead(json.decodeCase("CredentialRead", "CasePasswordRead", PasswordRead.serializer(), value))
        }
        "token" in value -> when {
          admitsToken(value, json, true) -> CaseToken(json.decodeCase("CredentialRead", "CaseToken", Token.serializer(), value))
          admitsPasswordRead(value, json, true) -> CasePasswordRead(json.decodeCase("CredentialRead", "CasePasswordRead", PasswordRead.serializer(), value))
          admitsToken(value, json, false) -> CaseToken(json.decodeCase("CredentialRead", "CaseToken", Token.serializer(), value))
          admitsPasswordRead(value, json, false) -> CasePasswordRead(json.decodeCase("CredentialRead", "CasePasswordRead", PasswordRead.serializer(), value))
          else -> CaseToken(json.decodeCase("CredentialRead", "CaseToken", Token.serializer(), value))
        }
        else -> throw UnionSerializationException(value, "expected one of the keys [login, token]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: CredentialRead) {
      when(value) {
        is CasePasswordRead -> encoder.encodeSerializableValue(PasswordRead.serializer(), value.value)
        is CaseToken -> encoder.encodeSerializableValue(Token.serializer(), value.value)
      }
    }
  }
}
