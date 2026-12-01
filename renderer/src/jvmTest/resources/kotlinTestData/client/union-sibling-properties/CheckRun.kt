package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.Set
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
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
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = CheckRun.Serializer::class)
public sealed interface CheckRun {
  public val name: String

  public val conclusion: String?

  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Completed.Serializer::class)
  public data class Completed(
    override val name: String,
    public val status: Status,
    override val conclusion: String,
    public val additional: JsonObject? = null,
  ) : CheckRun {
    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("completed")
      Completed("completed"),
      ;
    }

    public object Serializer : KSerializer<Completed> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> = setOf("name", "status", "conclusion")

      override fun serialize(encoder: Encoder, `value`: Completed) {
        val json = (encoder as JsonEncoder).json
        val known = json.encodeToJsonElement(generatedSerializer(), value.copy(additional = null)) as JsonObject
        val content = mutableMapOf<String, JsonElement>()
        known.forEach {
          if (it.key != "additional") {
            content[it.key] = it.value
          }
        }
        value.additional?.forEach {
          require(it.key !in knownNames) {
            "Completed.additional contains declared JSON property '" + it.key + "'"
          }
          content[it.key] = it.value
        }
        encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
      }

      override fun deserialize(decoder: Decoder): Completed {
        val json = (decoder as JsonDecoder).json
        val element = decoder.decodeSerializableValue(JsonObject.serializer())
        val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
        val additional = JsonObject(element - knownNames).ifEmpty { null }
        return known.copy(additional = additional)
      }
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = QueuedOrInProgress.Serializer::class)
  public data class QueuedOrInProgress(
    override val name: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val status: Status? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val conclusion: String? = null,
    public val additional: JsonObject? = null,
  ) : CheckRun {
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

    public object Serializer : KSerializer<QueuedOrInProgress> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> = setOf("name", "status", "conclusion")

      override fun serialize(encoder: Encoder, `value`: QueuedOrInProgress) {
        val json = (encoder as JsonEncoder).json
        val known = json.encodeToJsonElement(generatedSerializer(), value.copy(additional = null)) as JsonObject
        val content = mutableMapOf<String, JsonElement>()
        known.forEach {
          if (it.key != "additional") {
            content[it.key] = it.value
          }
        }
        value.additional?.forEach {
          require(it.key !in knownNames) {
            "QueuedOrInProgress.additional contains declared JSON property '" + it.key + "'"
          }
          content[it.key] = it.value
        }
        encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
      }

      override fun deserialize(decoder: Decoder): QueuedOrInProgress {
        val json = (decoder as JsonDecoder).json
        val element = decoder.decodeSerializableValue(JsonObject.serializer())
        val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
        val additional = JsonObject(element - knownNames).ifEmpty { null }
        return known.copy(additional = additional)
      }
    }
  }

  public object Serializer : KSerializer<CheckRun> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.sibling.properties.CheckRun", PolymorphicKind.SEALED) {
      element("Completed", Completed.serializer().descriptor)
      element("QueuedOrInProgress", QueuedOrInProgress.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): CheckRun {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val status = value["status"]) {
        null, JsonNull -> json.decodeCase("CheckRun", "QueuedOrInProgress", QueuedOrInProgress.serializer(), value)
        else -> when {
          !(status is JsonPrimitive && status.isString) -> throw UnionSerializationException(value, "expected 'status' to be a string")
          else -> when (status.content) {
            "completed" -> json.decodeCase("CheckRun", "Completed", Completed.serializer(), value)
            "queued", "in_progress" -> json.decodeCase("CheckRun", "QueuedOrInProgress", QueuedOrInProgress.serializer(), value)
            else -> throw UnionSerializationException(value, "expected 'status' to be one of [completed, queued, in_progress]")
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: CheckRun) {
      when(value) {
        is Completed -> encoder.encodeSerializableValue(Completed.serializer(), value)
        is QueuedOrInProgress -> encoder.encodeSerializableValue(QueuedOrInProgress.serializer(), value)
      }
    }
  }
}

internal fun admitsCheckRun_Completed(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsCheckRun_Completed_Status(property, json, exact) }
  && admitsRequired(value["conclusion"]) { property -> admitsString(property, json, exact) }

internal fun admitsCheckRun_Completed_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, CheckRun.Completed.Status.serializer().descriptor)

internal fun admitsCheckRun_QueuedOrInProgress(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["status"], json, exact) { property -> admitsCheckRun_QueuedOrInProgress_Status(property, json, exact) }
  && admitsOptional(value["conclusion"]) { property -> admitsString(property, json, exact) }

internal fun admitsCheckRun_QueuedOrInProgress_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, CheckRun.QueuedOrInProgress.Status.serializer().descriptor)
