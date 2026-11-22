package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Code.Serializer::class)
@OptIn(ExperimentalUuidApi::class)
public sealed interface Code {
  @Serializable
  public enum class AOrB(
    public val `value`: String,
  ) : Code {
    @SerialName("a")
    A("a"),
    @SerialName("b")
    B("b"),
    ;
  }

  @Serializable
  @JvmInline
  public value class CaseUuid(
    public val `value`: Uuid,
  ) : Code

  public object Serializer : KSerializer<Code> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.sibling.properties.Code", PolymorphicKind.SEALED) {
      element("AOrB", AOrB.serializer().descriptor)
      element("CaseUuid", Uuid.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Code {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
      return when (value.content) {
        "a", "b" -> json.decodeCase("Code", "AOrB", AOrB.serializer(), value)
        else -> when {
          admitsUuid(value, json, false) -> CaseUuid(json.decodeCase("Code", "CaseUuid", Uuid.serializer(), value))
          else -> throw UnionSerializationException(value, "expected a string of format uuid")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Code) {
      when(value) {
        is AOrB -> encoder.encodeSerializableValue(AOrB.serializer(), value)
        is CaseUuid -> encoder.encodeSerializableValue(Uuid.serializer(), value.value)
      }
    }
  }
}

internal fun admitsCode_AOrB(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Code.AOrB.serializer().descriptor)
