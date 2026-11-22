package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable(with = Bag.Serializer::class)
public sealed interface Bag {
  @Serializable
  @JvmInline
  public value class CaseTextBag(
    public val `value`: TextBag,
  ) : Bag

  @Serializable
  @JvmInline
  public value class CaseCountBag(
    public val `value`: CountBag,
  ) : Bag

  public object Serializer : KSerializer<Bag> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.asked.Bag", PolymorphicKind.SEALED) {
      element("CaseTextBag", TextBag.serializer().descriptor)
      element("CaseCountBag", CountBag.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Bag {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when {
        admitsTextBag(value, json, true) -> CaseTextBag(json.decodeCase("Bag", "CaseTextBag", TextBag.serializer(), value))
        admitsCountBag(value, json, true) -> CaseCountBag(json.decodeCase("Bag", "CaseCountBag", CountBag.serializer(), value))
        admitsTextBag(value, json, false) -> CaseTextBag(json.decodeCase("Bag", "CaseTextBag", TextBag.serializer(), value))
        admitsCountBag(value, json, false) -> CaseCountBag(json.decodeCase("Bag", "CaseCountBag", CountBag.serializer(), value))
        else -> CaseTextBag(json.decodeCase("Bag", "CaseTextBag", TextBag.serializer(), value))
      }
    }

    override fun serialize(encoder: Encoder, `value`: Bag) {
      when(value) {
        is CaseTextBag -> encoder.encodeSerializableValue(TextBag.serializer(), value.value)
        is CaseCountBag -> encoder.encodeSerializableValue(CountBag.serializer(), value.value)
      }
    }
  }
}

internal fun admitsBag(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (value !is JsonObject) return false
  return when {
    admitsTextBag(value, json, exact) -> true
    admitsCountBag(value, json, exact) -> true
    else -> false
  }
}
