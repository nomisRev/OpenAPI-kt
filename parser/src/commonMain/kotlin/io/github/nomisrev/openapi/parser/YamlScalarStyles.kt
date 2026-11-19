package io.github.nomisrev.openapi.parser

import com.charleskorn.kaml.Location
import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import com.charleskorn.kaml.YamlInput
import it.krzeminski.snakeyaml.engine.kmp.api.LoadSettings
import it.krzeminski.snakeyaml.engine.kmp.events.Event
import it.krzeminski.snakeyaml.engine.kmp.events.ScalarEvent
import it.krzeminski.snakeyaml.engine.kmp.exceptions.YamlEngineException
import it.krzeminski.snakeyaml.engine.kmp.parser.ParserImpl
import it.krzeminski.snakeyaml.engine.kmp.scanner.StreamReader
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.StringFormat
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.modules.SerializersModule

/**
 * The scalars of a YAML text that are not plain: quoted (`'1'`, `"1"`) or block (`|`, `>`) scalars, which YAML reads
 * as strings whatever they spell, and the text of every explicitly tagged scalar. kaml's [com.charleskorn.kaml.YamlScalar]
 * keeps only a scalar's content (it consults the style only to read a plain `null`, `~` or empty scalar as
 * [com.charleskorn.kaml.YamlNull]), so `'1'` and `1` are the same node there. Every node keeps the [Location] of the
 * event it was read from, though, so this reads the same text once more with kaml's own YAML parser (snakeyaml-engine)
 * and records, by location, every scalar event whose style is not plain or that has a tag; [toJsonElement] looks a
 * scalar up by its location. The tag is recorded too because kaml unwraps a tagged node before handing it to a
 * deserializer. An alias node has the location of its anchor, so it is read as the scalar it refers to.
 *
 * It reaches the deserializers through the [SerializersModule] of the [Yaml] instance that decodes the text
 * ([OpenApiYaml]), as a contextual entry: kotlinx.serialization has no other way to hand a decoder per-input state, and
 * every nested `decodeFromYamlNode` runs with that same module. That is why it is a [KSerializer] of itself; it is never
 * used to serialize anything.
 */
internal class YamlScalarStyles private constructor(private val scalars: Map<Location, Scalar>) :
  KSerializer<YamlScalarStyles> {

  /** A scalar of the text that is not plain, or has a tag: its [text] as written, without quotes or escapes. */
  class Scalar(val plain: Boolean, val tag: String?, val text: String)

  /** The scalar read at [location], or `null` when it is a plain scalar without a tag (or unknown). */
  fun scalarAt(location: Location): Scalar? = scalars[location]

  override val descriptor: SerialDescriptor =
    PrimitiveSerialDescriptor("io.github.nomisrev.openapi.parser.YamlScalarStyles", PrimitiveKind.STRING)

  override fun deserialize(decoder: Decoder): YamlScalarStyles =
    error("YamlScalarStyles is the per-document scalar style index, not a serializable value.")

  override fun serialize(encoder: Encoder, value: YamlScalarStyles): Unit =
    error("YamlScalarStyles is the per-document scalar style index, not a serializable value.")

  companion object {
    /** No style known: every scalar is resolved as plain, as for a [YamlInput] of a [Yaml] not made by [OpenApiYaml]. */
    val None: YamlScalarStyles = YamlScalarStyles(emptyMap())

    private val rootLocation = Location(1, 1)

    /**
     * Indexes [yaml] with the settings kaml uses for [OpenAPI.Yaml] (snakeyaml-engine's defaults: kaml only changes
     * the code point limit when one is configured, and ours is not). Malformed YAML yields what was read so far: kaml
     * reads the same text right after and reports the error with its own message.
     */
    fun of(yaml: String): YamlScalarStyles {
      val scalars = HashMap<Location, Scalar>()
      val settings = LoadSettings()
      val parser = ParserImpl(settings, StreamReader(settings, yaml))
      var rootPending = false
      try {
        while (parser.hasNext()) {
          val event = parser.next()
          if (event.eventId == Event.ID.DocumentStart) {
            rootPending = true
            continue
          }
          val isRoot = rootPending && event.eventId != Event.ID.DocumentEnd
          if (isRoot) rootPending = false
          if (event !is ScalarEvent) continue
          val mark = event.startMark ?: continue
          // kaml gives a document's root node the location 1:1 wherever it starts (after `---`, a comment, blank lines).
          val locations =
            listOfNotNull(Location(mark.line + 1, mark.column + 1), rootLocation.takeIf { isRoot })
          if (!event.plain || event.tag != null) {
            val scalar = Scalar(event.plain, event.tag, event.value)
            locations.forEach { scalars[it] = scalar }
          }
        }
      } catch (_: YamlEngineException) {
        // kaml reports the malformed YAML when it reads the same text.
      }
      return YamlScalarStyles(scalars)
    }
  }
}

/** The scalar styles of the text this decoder reads, or [YamlScalarStyles.None] when it was not read by [OpenApiYaml]. */
@OptIn(ExperimentalSerializationApi::class)
internal val YamlInput.scalarStyles: YamlScalarStyles
  get() = serializersModule.getContextual(YamlScalarStyles::class) as? YamlScalarStyles ?: YamlScalarStyles.None

/**
 * The YAML format of [OpenAPI]: kaml with [configuration], where every decoded text first has its [YamlScalarStyles]
 * indexed, so a JSON value read from it ([toJsonElement]) keeps the quoting of its scalars.
 */
internal class OpenApiYaml(private val configuration: YamlConfiguration) : StringFormat {
  private val yaml = Yaml(configuration = configuration)

  override val serializersModule: SerializersModule
    get() = yaml.serializersModule

  override fun <T> encodeToString(serializer: SerializationStrategy<T>, value: T): String =
    yaml.encodeToString(serializer, value)

  override fun <T> decodeFromString(deserializer: DeserializationStrategy<T>, string: String): T {
    val styles = YamlScalarStyles.of(string)
    val module = SerializersModule { contextual(YamlScalarStyles::class, styles) }
    return Yaml(serializersModule = module, configuration = configuration).decodeFromString(deserializer, string)
  }
}
