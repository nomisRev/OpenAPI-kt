package io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.cookie
import io.ktor.http.encodeURLParameter
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

public class Search internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      code: Code?,
      name: Name? = null,
      declared: DeclaredCode? = null,
      level: Level? = null,
      kind: Kind? = null,
      codes: List<Code?>? = null,
      levels: List<Levels?>? = null,
      xCode: Code? = null,
      xKind: XKind? = null,
      xDeclared: DeclaredCode? = null,
      session: Code? = null,
    ) {
      val response = __client.get("search") {
        if (code != null) {
          this.url.encodedParameters.append("code", code.value.toString().encodeURLParameter())
        }
        if (name != null) {
          this.url.encodedParameters.append("name", name.value.encodeURLParameter())
        }
        if (declared != null) {
          this.url.encodedParameters.append("declared", declared.value.toString().encodeURLParameter())
        }
        if (level != null) {
          this.url.encodedParameters.append("level", level.value.toString().encodeURLParameter())
        }
        if (kind != null) {
          this.url.encodedParameters.append("kind", kind.value.encodeURLParameter())
        }
        codes.orEmpty().filterNotNull().forEach { this.url.encodedParameters.append("codes", it.value.toString().encodeURLParameter()) }
        levels.orEmpty().filterNotNull().forEach { this.url.encodedParameters.append("levels", it.value.toString().encodeURLParameter()) }
        if (xCode != null) {
          `header`("X-Code", xCode.value.toString())
        }
        if (xKind != null) {
          `header`("X-Kind", xKind.value)
        }
        if (xDeclared != null) {
          `header`("X-Declared", xDeclared.value.toString())
        }
        if (session != null) {
          cookie("session", session.value.toString())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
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

    @Serializable(with = Levels.Serializer::class)
    public enum class Levels(
      public val `value`: Long,
    ) {
      `1`(1L),
      `2`(2L),
      ;

      internal object Serializer : KSerializer<Levels> {
        override val descriptor: SerialDescriptor =
            PrimitiveSerialDescriptor("Levels", PrimitiveKind.LONG)

        override fun serialize(encoder: Encoder, `value`: Levels) {
          encoder.encodeLong(value.value)
        }

        override fun deserialize(decoder: Decoder): Levels {
          val value = decoder.decodeLong()
          val member = Levels.entries.firstOrNull { it.value == value }
          return member ?: throw SerializationException("""Levels has no member with value $value""")
        }
      }
    }

    @Serializable
    public enum class XKind(
      public val `value`: String,
    ) {
      @SerialName("a")
      A("a"),
      @SerialName("b")
      B("b"),
      ;
    }
  }
}
