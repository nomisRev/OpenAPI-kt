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
import kotlinx.serialization.json.booleanOrNull

@Serializable(with = OkOrErr.Serializer::class)
public sealed interface OkOrErr {
  @Serializable
  @JvmInline
  public value class CaseOk(
    public val `value`: Ok,
  ) : OkOrErr

  @Serializable
  @JvmInline
  public value class CaseErr(
    public val `value`: Err,
  ) : OkOrErr

  public object Serializer : KSerializer<OkOrErr> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.OkOrErr", PolymorphicKind.SEALED) {
      element("CaseOk", Ok.serializer().descriptor)
      element("CaseErr", Err.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): OkOrErr {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val success = value["success"]) {
        null -> throw UnionSerializationException(value, "expected the key 'success'")
        else -> when {
          !(success is JsonPrimitive && !success.isString && success.booleanOrNull != null) -> throw UnionSerializationException(value, "expected 'success' to be a boolean")
          else -> when (success.booleanOrNull) {
            true -> CaseOk(json.decodeCase("OkOrErr", "CaseOk", Ok.serializer(), value))
            false -> CaseErr(json.decodeCase("OkOrErr", "CaseErr", Err.serializer(), value))
            else -> throw UnionSerializationException(value, "expected 'success' to be one of [true, false]")
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: OkOrErr) {
      when(value) {
        is CaseOk -> encoder.encodeSerializableValue(Ok.serializer(), value.value)
        is CaseErr -> encoder.encodeSerializableValue(Err.serializer(), value.value)
      }
    }
  }
}
