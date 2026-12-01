package io.github.nomisrev.render.test.client.`inline`.body.composite

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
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

public class CheckRuns internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public val put: Put = Put(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: Completed) {
      val response = __client.post("check-runs") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend operator fun invoke(body: QueuedOrInProgress) {
      val response = __client.post("check-runs") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @KeepGeneratedSerializer
    @Serializable(with = Completed.Serializer::class)
    public data class Completed(
      public val name: String,
      @SerialName("head_sha")
      public val headSha: String,
      public val status: Status,
      public val conclusion: Conclusion,
      public val additional: JsonObject? = null,
    ) {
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

        private val knownNames: Set<String> = setOf("name", "head_sha", "status", "conclusion")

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
      public val name: String,
      @SerialName("head_sha")
      public val headSha: String,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val status: Status? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val conclusion: Conclusion? = null,
      public val additional: JsonObject? = null,
    ) {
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

        private val knownNames: Set<String> = setOf("name", "head_sha", "status", "conclusion")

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

    @Serializable
    public enum class Conclusion(
      public val `value`: String,
    ) {
      @SerialName("success")
      Success("success"),
      @SerialName("failure")
      Failure("failure"),
      ;
    }
  }

  public class Put internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: Body) {
      val response = __client.put("check-runs") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable(with = Body.Serializer::class)
    public sealed interface Body {
      public val name: String

      public val conclusion: String?

      @Serializable
      public data class Completed(
        override val name: String,
        public val status: Status,
        override val conclusion: String,
      ) : Body {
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
      public data class QueuedOrInProgress(
        override val name: String,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val status: Status? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        override val conclusion: String? = null,
      ) : Body {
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

      public object Serializer : KSerializer<Body> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.github.nomisrev.render.test.client.inline.body.composite.CheckRuns.Put.Body", PolymorphicKind.SEALED) {
          element("Completed", Completed.serializer().descriptor)
          element("QueuedOrInProgress", QueuedOrInProgress.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): Body {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
            "status" in value -> when ((value["status"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
              "completed" -> json.decodeCase("CheckRuns.Put.Body", "Completed", Completed.serializer(), value)
              "queued", "in_progress" -> json.decodeCase("CheckRuns.Put.Body", "QueuedOrInProgress", QueuedOrInProgress.serializer(), value)
              else -> throw UnionSerializationException(value, "expected 'status' to be one of [completed, queued, in_progress]")
            }
            else -> when {
              admitsCheckRuns_Put_Body_QueuedOrInProgress(value, json, true) -> json.decodeCase("CheckRuns.Put.Body", "QueuedOrInProgress", QueuedOrInProgress.serializer(), value)
              admitsCheckRuns_Put_Body_Completed(value, json, true) -> json.decodeCase("CheckRuns.Put.Body", "Completed", Completed.serializer(), value)
              admitsCheckRuns_Put_Body_QueuedOrInProgress(value, json, false) -> json.decodeCase("CheckRuns.Put.Body", "QueuedOrInProgress", QueuedOrInProgress.serializer(), value)
              admitsCheckRuns_Put_Body_Completed(value, json, false) -> json.decodeCase("CheckRuns.Put.Body", "Completed", Completed.serializer(), value)
              else -> json.decodeCase("CheckRuns.Put.Body", "QueuedOrInProgress", QueuedOrInProgress.serializer(), value)
            }
          }
        }

        override fun serialize(encoder: Encoder, `value`: Body) {
          when(value) {
            is Completed -> encoder.encodeSerializableValue(Completed.serializer(), value)
            is QueuedOrInProgress -> encoder.encodeSerializableValue(QueuedOrInProgress.serializer(), value)
          }
        }
      }
    }
  }
}

internal fun admitsCheckRuns_Post_Completed(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["head_sha"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsCheckRuns_Post_Completed_Status(property, json, exact) }
  && admitsRequired(value["conclusion"]) { property -> admitsCheckRuns_Post_Conclusion(property, json, exact) }

internal fun admitsCheckRuns_Post_Completed_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, CheckRuns.Post.Completed.Status.serializer().descriptor)

internal fun admitsCheckRuns_Post_QueuedOrInProgress(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["head_sha"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["status"], json, exact) { property -> admitsCheckRuns_Post_QueuedOrInProgress_Status(property, json, exact) }
  && admitsOptionalEnum(value["conclusion"], json, exact) { property -> admitsCheckRuns_Post_Conclusion(property, json, exact) }

internal fun admitsCheckRuns_Post_QueuedOrInProgress_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, CheckRuns.Post.QueuedOrInProgress.Status.serializer().descriptor)

internal fun admitsCheckRuns_Post_Conclusion(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, CheckRuns.Post.Conclusion.serializer().descriptor)

internal fun admitsCheckRuns_Put_Body_Completed(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsCheckRuns_Put_Body_Completed_Status(property, json, exact) }
  && admitsRequired(value["conclusion"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "name", "status", "conclusion" -> true; else -> false } }

internal fun admitsCheckRuns_Put_Body_Completed_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, CheckRuns.Put.Body.Completed.Status.serializer().descriptor)

internal fun admitsCheckRuns_Put_Body_QueuedOrInProgress(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["status"], json, exact) { property -> admitsCheckRuns_Put_Body_QueuedOrInProgress_Status(property, json, exact) }
  && admitsOptional(value["conclusion"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "name", "status", "conclusion" -> true; else -> false } }

internal fun admitsCheckRuns_Put_Body_QueuedOrInProgress_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, CheckRuns.Put.Body.QueuedOrInProgress.Status.serializer().descriptor)
