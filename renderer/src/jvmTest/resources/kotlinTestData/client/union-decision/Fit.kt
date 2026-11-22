package io.github.nomisrev.render.test.client.union.decision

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

@Serializable(with = Fit.Serializer::class)
public sealed interface Fit {
  @Serializable
  @JvmInline
  public value class CaseBoth(
    public val `value`: Both,
  ) : Fit

  @Serializable
  @JvmInline
  public value class CaseOne(
    public val `value`: One,
  ) : Fit

  public object Serializer : KSerializer<Fit> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.Fit", PolymorphicKind.SEALED) {
      element("CaseBoth", Both.serializer().descriptor)
      element("CaseOne", One.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Fit {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "b" in value -> when {
          admitsBoth(value, json, true) -> CaseBoth(json.decodeCase("Fit", "CaseBoth", Both.serializer(), value))
          admitsOne(value, json, true) -> CaseOne(json.decodeCase("Fit", "CaseOne", One.serializer(), value))
          admitsBoth(value, json, false) -> CaseBoth(json.decodeCase("Fit", "CaseBoth", Both.serializer(), value))
          admitsOne(value, json, false) -> CaseOne(json.decodeCase("Fit", "CaseOne", One.serializer(), value))
          else -> CaseBoth(json.decodeCase("Fit", "CaseBoth", Both.serializer(), value))
        }
        else -> when {
          admitsOne(value, json, true) -> CaseOne(json.decodeCase("Fit", "CaseOne", One.serializer(), value))
          admitsBoth(value, json, true) -> CaseBoth(json.decodeCase("Fit", "CaseBoth", Both.serializer(), value))
          admitsOne(value, json, false) -> CaseOne(json.decodeCase("Fit", "CaseOne", One.serializer(), value))
          admitsBoth(value, json, false) -> CaseBoth(json.decodeCase("Fit", "CaseBoth", Both.serializer(), value))
          else -> CaseOne(json.decodeCase("Fit", "CaseOne", One.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Fit) {
      when(value) {
        is CaseBoth -> encoder.encodeSerializableValue(Both.serializer(), value.value)
        is CaseOne -> encoder.encodeSerializableValue(One.serializer(), value.value)
      }
    }
  }
}
