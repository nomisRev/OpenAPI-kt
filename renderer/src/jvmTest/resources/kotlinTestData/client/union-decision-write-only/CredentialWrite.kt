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

@Serializable(with = CredentialWrite.Serializer::class)
public sealed interface CredentialWrite {
  @Serializable
  @JvmInline
  public value class CasePasswordWrite(
    public val `value`: PasswordWrite,
  ) : CredentialWrite

  @Serializable
  @JvmInline
  public value class CaseToken(
    public val `value`: Token,
  ) : CredentialWrite

  public object Serializer : KSerializer<CredentialWrite> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.write.only.CredentialWrite", PolymorphicKind.SEALED) {
      element("CasePasswordWrite", PasswordWrite.serializer().descriptor)
      element("CaseToken", Token.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): CredentialWrite {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "secret" in value -> when {
          admitsPasswordWrite(value, json, true) -> CasePasswordWrite(json.decodeCase("CredentialWrite", "CasePasswordWrite", PasswordWrite.serializer(), value))
          admitsToken(value, json, true) -> CaseToken(json.decodeCase("CredentialWrite", "CaseToken", Token.serializer(), value))
          admitsPasswordWrite(value, json, false) -> CasePasswordWrite(json.decodeCase("CredentialWrite", "CasePasswordWrite", PasswordWrite.serializer(), value))
          admitsToken(value, json, false) -> CaseToken(json.decodeCase("CredentialWrite", "CaseToken", Token.serializer(), value))
          else -> CasePasswordWrite(json.decodeCase("CredentialWrite", "CasePasswordWrite", PasswordWrite.serializer(), value))
        }
        "token" in value -> when {
          admitsToken(value, json, true) -> CaseToken(json.decodeCase("CredentialWrite", "CaseToken", Token.serializer(), value))
          admitsPasswordWrite(value, json, true) -> CasePasswordWrite(json.decodeCase("CredentialWrite", "CasePasswordWrite", PasswordWrite.serializer(), value))
          admitsToken(value, json, false) -> CaseToken(json.decodeCase("CredentialWrite", "CaseToken", Token.serializer(), value))
          admitsPasswordWrite(value, json, false) -> CasePasswordWrite(json.decodeCase("CredentialWrite", "CasePasswordWrite", PasswordWrite.serializer(), value))
          else -> CaseToken(json.decodeCase("CredentialWrite", "CaseToken", Token.serializer(), value))
        }
        else -> throw UnionSerializationException(value, "expected one of the keys [secret, token]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: CredentialWrite) {
      when(value) {
        is CasePasswordWrite -> encoder.encodeSerializableValue(PasswordWrite.serializer(), value.value)
        is CaseToken -> encoder.encodeSerializableValue(Token.serializer(), value.value)
      }
    }
  }
}
