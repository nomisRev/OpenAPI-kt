package io.github.nomisrev.render.test.client.union.decision.tagged

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Event.Serializer::class)
public sealed interface Event {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Sent(
    public val type: Type,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val text: String? = null,
  ) : Event {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("message")
      Message("message"),
      ;
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Received(
    public val type: Type,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val text: String? = null,
  ) : Event {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("message")
      Message("message"),
      ;
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Note(
    public val type: Type,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val text: String? = null,
  ) : Event {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("note")
      Note("note"),
      ;
    }
  }

  public object Serializer : KSerializer<Event> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.tagged.Event", PolymorphicKind.SEALED) {
      element("Sent", Sent.serializer().descriptor)
      element("Received", Received.serializer().descriptor)
      element("Note", Note.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Event {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "message" -> json.decodeCase("Event", "Sent", Sent.serializer(), value)
        "note" -> json.decodeCase("Event", "Note", Note.serializer(), value)
        else -> throw UnionSerializationException(value, "expected 'type' to be one of [message, note]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Event) {
      when(value) {
        is Sent -> encoder.encodeSerializableValue(Sent.serializer(), value)
        is Received -> encoder.encodeSerializableValue(Received.serializer(), value)
        is Note -> encoder.encodeSerializableValue(Note.serializer(), value)
      }
    }
  }
}

internal fun admitsEvent_Sent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsEvent_Sent_Type(property, json, exact) }
  && admitsOptional(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "text" -> true; else -> false } }

internal fun admitsEvent_Sent_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Event.Sent.Type.serializer().descriptor)

internal fun admitsEvent_Received(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsEvent_Received_Type(property, json, exact) }
  && admitsOptional(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "text" -> true; else -> false } }

internal fun admitsEvent_Received_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Event.Received.Type.serializer().descriptor)

internal fun admitsEvent_Note(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsEvent_Note_Type(property, json, exact) }
  && admitsOptional(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "text" -> true; else -> false } }

internal fun admitsEvent_Note_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Event.Note.Type.serializer().descriptor)
