package io.github.nomisrev.render.test.client.union.admits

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

@Serializable(with = Trigger.Serializer::class)
public sealed interface Trigger {
  @Serializable
  @JvmInline
  public value class CaseEverything(
    public val `value`: Everything,
  ) : Trigger

  @Serializable
  @JvmInline
  public value class CaseJsonObject(
    public val `value`: JsonObject,
  ) : Trigger

  public object Serializer : KSerializer<Trigger> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.Trigger", PolymorphicKind.SEALED) {
      element("CaseEverything", Everything.serializer().descriptor)
      element("CaseJsonObject", JsonObject.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Trigger {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        else -> when {
          admitsEverything(value, json, false) -> CaseEverything(json.decodeCase("Trigger", "CaseEverything", Everything.serializer(), value))
          else -> CaseJsonObject(json.decodeCase("Trigger", "CaseJsonObject", JsonObject.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Trigger) {
      when(value) {
        is CaseEverything -> encoder.encodeSerializableValue(Everything.serializer(), value.value)
        is CaseJsonObject -> encoder.encodeSerializableValue(JsonObject.serializer(), value.value)
      }
    }
  }
}
