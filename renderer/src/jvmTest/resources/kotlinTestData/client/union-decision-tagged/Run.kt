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

@Serializable(with = Run.Serializer::class)
public sealed interface Run {
  @Serializable
  public data class Completed(
    public val status: Status,
    public val conclusion: String,
  ) : Run {
    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("completed")
      Completed("completed"),
      ;
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Pending(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val status: Status? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val conclusion: String? = null,
  ) : Run {
    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("queued")
      Queued("queued"),
      @SerialName("in_progress")
      InProgress("in_progress"),
      ;
    }
  }

  public object Serializer : KSerializer<Run> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.tagged.Run", PolymorphicKind.SEALED) {
      element("Completed", Completed.serializer().descriptor)
      element("Pending", Pending.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Run {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "status" in value -> when ((value["status"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
          "completed" -> json.decodeCase("Run", "Completed", Completed.serializer(), value)
          "queued", "in_progress" -> json.decodeCase("Run", "Pending", Pending.serializer(), value)
          else -> throw UnionSerializationException(value, "expected 'status' to be one of [completed, queued, in_progress]")
        }
        else -> when {
          admitsRun_Pending(value, json, true) -> json.decodeCase("Run", "Pending", Pending.serializer(), value)
          admitsRun_Completed(value, json, true) -> json.decodeCase("Run", "Completed", Completed.serializer(), value)
          admitsRun_Pending(value, json, false) -> json.decodeCase("Run", "Pending", Pending.serializer(), value)
          admitsRun_Completed(value, json, false) -> json.decodeCase("Run", "Completed", Completed.serializer(), value)
          else -> json.decodeCase("Run", "Pending", Pending.serializer(), value)
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Run) {
      when(value) {
        is Completed -> encoder.encodeSerializableValue(Completed.serializer(), value)
        is Pending -> encoder.encodeSerializableValue(Pending.serializer(), value)
      }
    }
  }
}

internal fun admitsRun_Completed(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["status"]) { property -> admitsRun_Completed_Status(property, json, exact) }
  && admitsRequired(value["conclusion"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "status", "conclusion" -> true; else -> false } }

internal fun admitsRun_Completed_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Run.Completed.Status.serializer().descriptor)

internal fun admitsRun_Pending(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptionalEnum(value["status"], json, exact) { property -> admitsRun_Pending_Status(property, json, exact) }
  && admitsOptional(value["conclusion"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "status", "conclusion" -> true; else -> false } }

internal fun admitsRun_Pending_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Run.Pending.Status.serializer().descriptor)
