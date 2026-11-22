package io.github.nomisrev.render.test.client.union.decision.properties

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
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = ByNumberOrByName.Serializer::class)
public sealed interface ByNumberOrByName {
  @Serializable
  @JvmInline
  public value class CaseByNumber(
    public val `value`: ByNumber,
  ) : ByNumberOrByName

  @Serializable
  @JvmInline
  public value class CaseByName(
    public val `value`: ByName,
  ) : ByNumberOrByName

  public object Serializer : KSerializer<ByNumberOrByName> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.ByNumberOrByName", PolymorphicKind.SEALED) {
      element("CaseByNumber", ByNumber.serializer().descriptor)
      element("CaseByName", ByName.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ByNumberOrByName {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val owner = value["owner"]) {
        null -> throw UnionSerializationException(value, "expected the key 'owner'")
        else -> when {
          owner !is JsonObject -> throw UnionSerializationException(value, "expected 'owner' to be an object")
          else -> when (val idOfOwner = owner["id"]) {
            null -> throw UnionSerializationException(value, "expected 'owner' to have the key 'id'")
            else -> when {
              idOfOwner is JsonPrimitive && idOfOwner.isString -> CaseByName(json.decodeCase("ByNumberOrByName", "CaseByName", ByName.serializer(), value))
              idOfOwner is JsonPrimitive && !idOfOwner.isString && idOfOwner.doubleOrNull != null -> CaseByNumber(json.decodeCase("ByNumberOrByName", "CaseByNumber", ByNumber.serializer(), value))
              else -> throw UnionSerializationException(value, "expected 'id' of 'owner' to be a string or a number")
            }
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: ByNumberOrByName) {
      when(value) {
        is CaseByNumber -> encoder.encodeSerializableValue(ByNumber.serializer(), value.value)
        is CaseByName -> encoder.encodeSerializableValue(ByName.serializer(), value.value)
      }
    }
  }
}
