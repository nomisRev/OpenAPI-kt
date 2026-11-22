package io.github.nomisrev.render.test.client.union.decision.tagged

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
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = FelineOrCanine.Serializer::class)
public sealed interface FelineOrCanine {
  @Serializable
  @JvmInline
  public value class CaseFeline(
    public val `value`: Animal.Feline,
  ) : FelineOrCanine

  @Serializable
  @JvmInline
  public value class CaseCanine(
    public val `value`: Animal.Canine,
  ) : FelineOrCanine

  public object Serializer : KSerializer<FelineOrCanine> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.tagged.FelineOrCanine", PolymorphicKind.SEALED) {
      element("CaseFeline", Animal.Feline.serializer().descriptor)
      element("CaseCanine", Animal.Canine.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): FelineOrCanine {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["species"] as? JsonPrimitive)?.takeIf { it.isString }?.content) {
        "feline" -> CaseFeline(json.decodeCase("FelineOrCanine", "CaseFeline", Animal.Feline.serializer(), value))
        "canine" -> CaseCanine(json.decodeCase("FelineOrCanine", "CaseCanine", Animal.Canine.serializer(), value))
        else -> throw UnionSerializationException(value, "expected 'species' to be one of [feline, canine]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: FelineOrCanine) {
      when(value) {
        is CaseFeline -> encoder.encodeSerializableValue(Animal.Feline.serializer(), value.value)
        is CaseCanine -> encoder.encodeSerializableValue(Animal.Canine.serializer(), value.value)
      }
    }
  }
}
