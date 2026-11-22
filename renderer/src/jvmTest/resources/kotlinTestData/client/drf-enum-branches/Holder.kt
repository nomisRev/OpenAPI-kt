package io.github.nomisrev.render.test.client.drf.`enum`.branches

import kotlin.OptIn
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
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
import kotlinx.serialization.json.JsonPrimitive

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Holder(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val source: Optional<Source> = Optional.Absent,
  public val requiredSource: RequiredSource?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val pair: Optional<SourceEnum> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val direct: Optional<JsonElement> = Optional.Absent,
) {
  @Serializable(with = RequiredSource.Serializer::class)
  public sealed interface RequiredSource {
    @Serializable
    @JvmInline
    public value class CaseSourceEnum(
      public val `value`: SourceEnum,
    ) : RequiredSource

    @Serializable
    @JvmInline
    public value class CaseBlankEnum(
      public val `value`: BlankEnum,
    ) : RequiredSource

    public object Serializer : KSerializer<RequiredSource> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.client.drf.enum.branches.Holder.RequiredSource", PolymorphicKind.SEALED) {
        element("CaseSourceEnum", SourceEnum.serializer().descriptor)
        element("CaseBlankEnum", BlankEnum.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): RequiredSource {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
        return when (value.content) {
          "a", "b" -> CaseSourceEnum(json.decodeCase("Holder.RequiredSource", "CaseSourceEnum", SourceEnum.serializer(), value))
          "" -> CaseBlankEnum(json.decodeCase("Holder.RequiredSource", "CaseBlankEnum", BlankEnum.serializer(), value))
          else -> throw UnionSerializationException(value, "expected one of [a, b, ]")
        }
      }

      override fun serialize(encoder: Encoder, `value`: RequiredSource) {
        when(value) {
          is CaseSourceEnum -> encoder.encodeSerializableValue(SourceEnum.serializer(), value.value)
          is CaseBlankEnum -> encoder.encodeSerializableValue(BlankEnum.serializer(), value.value)
        }
      }
    }
  }

  @Serializable(with = Source.Serializer::class)
  public sealed interface Source {
    @Serializable
    @JvmInline
    public value class CaseSourceEnum(
      public val `value`: SourceEnum,
    ) : Source

    @Serializable
    @JvmInline
    public value class CaseBlankEnum(
      public val `value`: BlankEnum,
    ) : Source

    public object Serializer : KSerializer<Source> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.client.drf.enum.branches.Holder.Source", PolymorphicKind.SEALED) {
        element("CaseSourceEnum", SourceEnum.serializer().descriptor)
        element("CaseBlankEnum", BlankEnum.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Source {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
        return when (value.content) {
          "a", "b" -> CaseSourceEnum(json.decodeCase("Holder.Source", "CaseSourceEnum", SourceEnum.serializer(), value))
          "" -> CaseBlankEnum(json.decodeCase("Holder.Source", "CaseBlankEnum", BlankEnum.serializer(), value))
          else -> throw UnionSerializationException(value, "expected one of [a, b, ]")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Source) {
        when(value) {
          is CaseSourceEnum -> encoder.encodeSerializableValue(SourceEnum.serializer(), value.value)
          is CaseBlankEnum -> encoder.encodeSerializableValue(BlankEnum.serializer(), value.value)
        }
      }
    }
  }
}
