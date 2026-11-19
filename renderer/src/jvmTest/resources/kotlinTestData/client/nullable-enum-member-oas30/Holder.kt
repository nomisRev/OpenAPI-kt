package io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30

import kotlin.Long
import kotlin.OptIn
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
  public val code: Code?,
  public val nullableCode: NullableCode?,
  public val declaredCode: DeclaredCode?,
  public val name: Name?,
  public val nullableName: NullableName?,
  public val declaredName: DeclaredName?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val optionalCode: Optional<Code> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val optionalDeclaredCode: Optional<DeclaredCode> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val optionalName: Optional<Name> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val optionalDeclaredName: Optional<DeclaredName> = Optional.Absent,
  public val wrappedCode: Code?,
  public val wrappedPlainCode: PlainCode?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val defaultLevel: Optional<DefaultLevel> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val defaultDeclaredLevel: Optional<DefaultDeclaredLevel> = Optional.Absent,
) {
  @Serializable(with = DefaultDeclaredLevel.Serializer::class)
  public enum class DefaultDeclaredLevel(
    public val `value`: Long,
  ) {
    `1`(1L),
    `2`(2L),
    ;

    internal object Serializer : KSerializer<DefaultDeclaredLevel> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("DefaultDeclaredLevel", PrimitiveKind.LONG)

      override fun serialize(encoder: Encoder, `value`: DefaultDeclaredLevel) {
        encoder.encodeLong(value.value)
      }

      override fun deserialize(decoder: Decoder): DefaultDeclaredLevel {
        val value = decoder.decodeLong()
        val member = DefaultDeclaredLevel.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""DefaultDeclaredLevel has no member with value $value""")
      }
    }
  }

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
}
