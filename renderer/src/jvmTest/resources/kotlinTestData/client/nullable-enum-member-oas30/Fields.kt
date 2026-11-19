package io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Fields(
  public val code: Code?,
  public val requiredDeclared: DeclaredCode?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val declared: Optional<DeclaredCode> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val name: Optional<Name> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val declaredName: Optional<DeclaredName> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val plainName: PlainName? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val level: Optional<Level> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val kind: Optional<Kind> = Optional.Absent,
) {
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
}
