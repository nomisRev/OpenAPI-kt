package io.github.nomisrev.render.test.client.union.decision.asked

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

@Serializable(with = Holder.Serializer::class)
public sealed interface Holder {
  @Serializable
  @JvmInline
  public value class CaseAsked(
    public val `value`: Asked,
  ) : Holder

  @Serializable
  @JvmInline
  public value class CaseJsonObject(
    public val `value`: JsonObject,
  ) : Holder

  public object Serializer : KSerializer<Holder> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.asked.Holder", PolymorphicKind.SEALED) {
      element("CaseAsked", Asked.serializer().descriptor)
      element("CaseJsonObject", JsonObject.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Holder {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "stage" in value || "problem" in value || "reading" in value || "rows" in value || "lists" in value || "event" in value || "chain" in value || "deep" in value || "bag" in value || "precision" in value || "stamp" in value -> CaseAsked(json.decodeCase("Holder", "CaseAsked", Asked.serializer(), value))
        else -> CaseJsonObject(json.decodeCase("Holder", "CaseJsonObject", JsonObject.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: Holder) {
      when(value) {
        is CaseAsked -> encoder.encodeSerializableValue(Asked.serializer(), value.value)
        is CaseJsonObject -> encoder.encodeSerializableValue(JsonObject.serializer(), value.value)
      }
    }
  }
}
