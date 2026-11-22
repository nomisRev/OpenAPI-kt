package io.github.nomisrev.render.test.client.union.decision.tagged

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Grade.Serializer::class)
public sealed interface Grade {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Low(
    public val level: Level,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val why: String? = null,
  ) : Grade {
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

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class `3`(
    public val level: Level,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val who: String? = null,
  ) : Grade {
    @Serializable(with = Level.Serializer::class)
    public enum class Level(
      public val `value`: Long,
    ) {
      `3`(3L),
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

  public object Serializer : KSerializer<Grade> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.tagged.Grade", PolymorphicKind.SEALED) {
      element("Low", Low.serializer().descriptor)
      element("3", `3`.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Grade {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["level"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "1", "2" -> json.decodeCase("Grade", "Low", Low.serializer(), value)
        "3" -> json.decodeCase("Grade", "3", `3`.serializer(), value)
        else -> throw UnionSerializationException(value, "expected 'level' to be one of [1, 2, 3]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Grade) {
      when(value) {
        is Low -> encoder.encodeSerializableValue(Low.serializer(), value)
        is `3` -> encoder.encodeSerializableValue(`3`.serializer(), value)
      }
    }
  }
}
