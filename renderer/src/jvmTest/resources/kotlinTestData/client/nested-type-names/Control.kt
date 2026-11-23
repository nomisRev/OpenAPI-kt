package io.github.nomisrev.render.test.client.nested.type.names

import kotlin.Int
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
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
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Control(
  @SerialName("first-name")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val firstName: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val address: Address? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val kind: Kind? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val tags: List<Tags>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val choice: Choice? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Address(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val street: String? = null,
  )

  @Serializable(with = Choice.Serializer::class)
  public sealed interface Choice {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : Choice

    @Serializable
    @JvmInline
    public value class CaseInt(
      public val `value`: Int,
    ) : Choice

    public object Serializer : KSerializer<Choice> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.client.nested.type.names.Control.Choice", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseInt", Int.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Choice {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Control.Choice", "CaseString", String.serializer(), value))
          value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseInt(json.decodeCase("Control.Choice", "CaseInt", Int.serializer(), value))
          else -> throw UnionSerializationException(value, "expected a string or a number")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Choice) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseInt -> encoder.encodeSerializableValue(Int.serializer(), value.value)
        }
      }
    }
  }

  @Serializable
  public enum class Kind(
    public val `value`: String,
  ) {
    @SerialName("a")
    A("a"),
    @SerialName("b")
    B("b"),
    ;
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Tags(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val label: String? = null,
  )
}
