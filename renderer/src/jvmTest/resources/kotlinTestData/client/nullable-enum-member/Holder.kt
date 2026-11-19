package io.github.nomisrev.render.test.client.nullable.`enum`.member

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Holder(
  public val code: MaybeCode?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val optionalCode: Optional<MaybeCode> = Optional.Absent,
  public val name: MaybeName?,
  public val flag: MaybeFlag?,
  public val level: Level?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val optionalLevel: Optional<OptionalLevel> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val nullableLevel: Optional<NullableLevel> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val defaultLevel: Optional<DefaultLevel> = Optional.Absent,
  public val codes: List<MaybeCode?>,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val status: Optional<OpenStatus> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val onlyNull: Optional<String> = Optional.Absent,
) {
  @Serializable(with = DefaultLevel.Serializer::class)
  public enum class DefaultLevel(
    public val `value`: Long,
  ) {
    `1`(1L),
    `2`(2L),
    ;

    internal object Serializer : KSerializer<DefaultLevel> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("DefaultLevel", PrimitiveKind.LONG)

      override fun serialize(encoder: Encoder, `value`: DefaultLevel) {
        encoder.encodeLong(value.value)
      }

      override fun deserialize(decoder: Decoder): DefaultLevel {
        val value = decoder.decodeLong()
        val member = DefaultLevel.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""DefaultLevel has no member with value $value""")
      }
    }
  }

  @Serializable(with = Level.Serializer::class)
  public enum class Level(
    public val `value`: Long,
  ) {
    `1`(1L),
    `2`(2L),
    ;

    internal object Serializer : KSerializer<Level> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("Level", PrimitiveKind.LONG)

      override fun serialize(encoder: Encoder, `value`: Level) {
        encoder.encodeLong(value.value)
      }

      override fun deserialize(decoder: Decoder): Level {
        val value = decoder.decodeLong()
        val member = Level.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""Level has no member with value $value""")
      }
    }
  }

  @Serializable(with = NullableLevel.Serializer::class)
  public enum class NullableLevel(
    public val `value`: Long,
  ) {
    `1`(1L),
    `2`(2L),
    ;

    internal object Serializer : KSerializer<NullableLevel> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("NullableLevel", PrimitiveKind.LONG)

      override fun serialize(encoder: Encoder, `value`: NullableLevel) {
        encoder.encodeLong(value.value)
      }

      override fun deserialize(decoder: Decoder): NullableLevel {
        val value = decoder.decodeLong()
        val member = NullableLevel.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""NullableLevel has no member with value $value""")
      }
    }
  }

  @Serializable(with = OptionalLevel.Serializer::class)
  public enum class OptionalLevel(
    public val `value`: Long,
  ) {
    `1`(1L),
    `2`(2L),
    ;

    internal object Serializer : KSerializer<OptionalLevel> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("OptionalLevel", PrimitiveKind.LONG)

      override fun serialize(encoder: Encoder, `value`: OptionalLevel) {
        encoder.encodeLong(value.value)
      }

      override fun deserialize(decoder: Decoder): OptionalLevel {
        val value = decoder.decodeLong()
        val member = OptionalLevel.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""OptionalLevel has no member with value $value""")
      }
    }
  }
}
