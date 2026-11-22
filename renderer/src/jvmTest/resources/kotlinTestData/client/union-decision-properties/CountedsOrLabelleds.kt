package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.OptIn
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = CountedsOrLabelleds.Serializer::class)
public sealed interface CountedsOrLabelleds {
  @Serializable
  @JvmInline
  public value class CaseCountedList(
    public val `value`: List<Counted>,
  ) : CountedsOrLabelleds

  @Serializable
  @JvmInline
  public value class CaseLabelledList(
    public val `value`: List<Labelled>,
  ) : CountedsOrLabelleds

  public object Serializer : KSerializer<CountedsOrLabelleds> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.CountedsOrLabelleds", PolymorphicKind.SEALED) {
      element("CaseCountedList", ListSerializer(Counted.serializer()).descriptor)
      element("CaseLabelledList", ListSerializer(Labelled.serializer()).descriptor)
    }

    override fun deserialize(decoder: Decoder): CountedsOrLabelleds {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
      return when (val first = value.firstOrNull()) {
        null -> CaseCountedList(json.decodeCase("CountedsOrLabelleds", "CaseCountedList", ListSerializer(Counted.serializer()), value))
        else -> when {
          first !is JsonObject -> throw UnionSerializationException(value, "expected the first element to be an object")
          else -> when (val amountOfFirst = first["amount"]) {
            null -> throw UnionSerializationException(value, "expected the first element to have the key 'amount'")
            else -> when {
              amountOfFirst is JsonPrimitive && amountOfFirst.isString -> CaseLabelledList(json.decodeCase("CountedsOrLabelleds", "CaseLabelledList", ListSerializer(Labelled.serializer()), value))
              amountOfFirst is JsonPrimitive && !amountOfFirst.isString && amountOfFirst.doubleOrNull != null -> CaseCountedList(json.decodeCase("CountedsOrLabelleds", "CaseCountedList", ListSerializer(Counted.serializer()), value))
              else -> throw UnionSerializationException(value, "expected 'amount' of the first element to be a string or a number")
            }
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: CountedsOrLabelleds) {
      when(value) {
        is CaseCountedList -> encoder.encodeSerializableValue(ListSerializer(Counted.serializer()), value.value)
        is CaseLabelledList -> encoder.encodeSerializableValue(ListSerializer(Labelled.serializer()), value.value)
      }
    }
  }
}
