package io.github.nomisrev.render.test.client.nullable.`enum`.member

import kotlin.Boolean
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable(with = OpenStatus.Serializer::class)
public sealed interface OpenStatus {
  public val `value`: String

  @Serializable
  @JvmInline
  public value class CaseString(
    override val `value`: String,
  ) : OpenStatus

  @Serializable
  public enum class OpenOrClosed(
    override val `value`: String,
  ) : OpenStatus {
    @SerialName("open")
    Open("open"),
    @SerialName("closed")
    Closed("closed"),
    ;
  }

  public object Serializer : KSerializer<OpenStatus> {
    override val descriptor: SerialDescriptor = String.serializer().descriptor

    override fun serialize(encoder: Encoder, `value`: OpenStatus) {
      when(value) {
        OpenOrClosed.Open -> encoder.encodeString("open")
        OpenOrClosed.Closed -> encoder.encodeString("closed")
        is CaseString -> encoder.encodeString(value.value)
      }
    }

    override fun deserialize(decoder: Decoder): OpenStatus = when(val value = decoder.decodeString()) {
      "open" -> OpenOrClosed.Open
      "closed" -> OpenOrClosed.Closed
      else -> CaseString(value)
    }
  }
}

internal fun admitsOpenStatus_OpenOrClosed(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, OpenStatus.OpenOrClosed.serializer().descriptor)
