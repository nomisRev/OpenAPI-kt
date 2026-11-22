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
        "pet" in value || "owner" in value || "open" in value || "counted" in value || "empty" in value || "labels" in value || "pets" in value || "rows" in value || "blob" in value || "color" in value || "nully" in value || "maybeColor" in value || "level" in value || "big" in value || "ratio" in value || "portion" in value || "flag" in value || "loose" in value || "name" in value || "count" in value || "total" in value || "amount" in value || "fraction" in value || "truth" in value || "moment" in value || "day" in value || "key" in value || "maybeName" in value || "id" in value || "openColor" in value || "payment" in value || "animal" in value -> CaseEverything(json.decodeCase("Trigger", "CaseEverything", Everything.serializer(), value))
        else -> CaseJsonObject(json.decodeCase("Trigger", "CaseJsonObject", JsonObject.serializer(), value))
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
