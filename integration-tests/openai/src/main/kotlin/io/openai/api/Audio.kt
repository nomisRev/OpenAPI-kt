package io.openai.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.delete
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import io.openai.api.multipart.FilePart
import io.openai.model.AudioResponseFormat
import io.openai.model.CreateSpeechRequest
import io.openai.model.CreateSpeechResponseStreamEvent
import io.openai.model.CreateTranscriptionRequest
import io.openai.model.CreateTranscriptionResponseDiarizedJson
import io.openai.model.CreateTranscriptionResponseJson
import io.openai.model.CreateTranscriptionResponseStreamEvent
import io.openai.model.CreateTranscriptionResponseVerboseJson
import io.openai.model.CreateTranslationRequest
import io.openai.model.CreateTranslationResponseJson
import io.openai.model.CreateTranslationResponseVerboseJson
import io.openai.model.TranscriptionInclude
import io.openai.model.UpdateVoiceConsentRequest
import io.openai.model.VoiceConsentDeletedResource
import io.openai.model.VoiceConsentListResource
import io.openai.model.VoiceConsentResource
import io.openai.model.VoiceResource
import io.openai.model.admitsCreateTranscriptionResponseDiarizedJson
import io.openai.model.admitsCreateTranscriptionResponseJson
import io.openai.model.admitsCreateTranscriptionResponseVerboseJson
import io.openai.model.admitsCreateTranslationResponseJson
import io.openai.model.admitsCreateTranslationResponseVerboseJson
import kotlin.Boolean
import kotlin.ByteArray
import kotlin.Double
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class Audio internal constructor(
  private val __client: HttpClient,
) {
  public val speech: Speech = Speech(__client)

  public val transcriptions: Transcriptions = Transcriptions(__client)

  public val translations: Translations = Translations(__client)

  public val voiceConsents: VoiceConsents = VoiceConsents(__client)

  public val voices: Voices = Voices(__client)

  public class Speech internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun octetStream(body: CreateSpeechRequest): ByteArray {
        val response = __client.post("audio/speech") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.OctetStream)
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun textEventStream(body: CreateSpeechRequest): CreateSpeechResponseStreamEvent {
        val response = __client.post("audio/speech") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType("text", "event-stream"))
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }

  public class Transcriptions internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun json(
        `file`: ByteArray,
        model: CreateTranscriptionRequest.Model,
        language: String? = null,
        prompt: String? = null,
        responseFormat: AudioResponseFormat? = null,
        temperature: Double? = null,
        include: List<TranscriptionInclude>? = null,
        timestampGranularities: List<CreateTranscriptionRequest.TimestampGranularities>? = null,
        stream: Boolean? = null,
        chunkingStrategy: CreateTranscriptionRequest.ChunkingStrategy? = null,
        knownSpeakerNames: List<String>? = null,
        knownSpeakerReferences: List<String>? = null,
      ): JsonResponse {
        val response = __client.post("audio/transcriptions") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            append("file", file)
            when (model) {
              is CreateTranscriptionRequest.Model.CaseString -> {
                append("model", model.value)
              }
              is CreateTranscriptionRequest.Model.CaseEnum -> {
                append("model", model.value)
              }
            }
            if (language != null) {
              append("language", language)
            }
            if (prompt != null) {
              append("prompt", prompt)
            }
            if (responseFormat != null) {
              append("response_format", responseFormat.value)
            }
            if (temperature != null) {
              append("temperature", temperature)
            }
            if (include != null) {
              include.forEach {
                append("include", it.value)
              }
            }
            if (timestampGranularities != null) {
              timestampGranularities.forEach {
                append("timestamp_granularities", it.value)
              }
            }
            if (stream != null) {
              append("stream", stream)
            }
            if (chunkingStrategy != null) {
              when (chunkingStrategy) {
                is CreateTranscriptionRequest.ChunkingStrategy.Auto -> {
                  append("chunking_strategy", chunkingStrategy.value)
                }
                else -> {
                  append("chunking_strategy", Json.encodeToString<CreateTranscriptionRequest.ChunkingStrategy>(chunkingStrategy))
                }
              }
            }
            if (knownSpeakerNames != null) {
              knownSpeakerNames.forEach {
                append("known_speaker_names", it)
              }
            }
            if (knownSpeakerReferences != null) {
              knownSpeakerReferences.forEach {
                append("known_speaker_references", it)
              }
            }
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun jsonFiles(
        `file`: FilePart,
        model: CreateTranscriptionRequest.Model,
        language: String? = null,
        prompt: String? = null,
        responseFormat: AudioResponseFormat? = null,
        temperature: Double? = null,
        include: List<TranscriptionInclude>? = null,
        timestampGranularities: List<CreateTranscriptionRequest.TimestampGranularities>? = null,
        stream: Boolean? = null,
        chunkingStrategy: CreateTranscriptionRequest.ChunkingStrategy? = null,
        knownSpeakerNames: List<String>? = null,
        knownSpeakerReferences: List<String>? = null,
      ): JsonResponse {
        val response = __client.post("audio/transcriptions") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            file.appendTo(this, "file")
            when (model) {
              is CreateTranscriptionRequest.Model.CaseString -> {
                append("model", model.value)
              }
              is CreateTranscriptionRequest.Model.CaseEnum -> {
                append("model", model.value)
              }
            }
            if (language != null) {
              append("language", language)
            }
            if (prompt != null) {
              append("prompt", prompt)
            }
            if (responseFormat != null) {
              append("response_format", responseFormat.value)
            }
            if (temperature != null) {
              append("temperature", temperature)
            }
            if (include != null) {
              include.forEach {
                append("include", it.value)
              }
            }
            if (timestampGranularities != null) {
              timestampGranularities.forEach {
                append("timestamp_granularities", it.value)
              }
            }
            if (stream != null) {
              append("stream", stream)
            }
            if (chunkingStrategy != null) {
              when (chunkingStrategy) {
                is CreateTranscriptionRequest.ChunkingStrategy.Auto -> {
                  append("chunking_strategy", chunkingStrategy.value)
                }
                else -> {
                  append("chunking_strategy", Json.encodeToString<CreateTranscriptionRequest.ChunkingStrategy>(chunkingStrategy))
                }
              }
            }
            if (knownSpeakerNames != null) {
              knownSpeakerNames.forEach {
                append("known_speaker_names", it)
              }
            }
            if (knownSpeakerReferences != null) {
              knownSpeakerReferences.forEach {
                append("known_speaker_references", it)
              }
            }
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun textEventStream(
        `file`: ByteArray,
        model: CreateTranscriptionRequest.Model,
        language: String? = null,
        prompt: String? = null,
        responseFormat: AudioResponseFormat? = null,
        temperature: Double? = null,
        include: List<TranscriptionInclude>? = null,
        timestampGranularities: List<CreateTranscriptionRequest.TimestampGranularities>? = null,
        stream: Boolean? = null,
        chunkingStrategy: CreateTranscriptionRequest.ChunkingStrategy? = null,
        knownSpeakerNames: List<String>? = null,
        knownSpeakerReferences: List<String>? = null,
      ): CreateTranscriptionResponseStreamEvent {
        val response = __client.post("audio/transcriptions") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType("text", "event-stream"))
          setBody(MultiPartFormDataContent(formData {
            append("file", file)
            when (model) {
              is CreateTranscriptionRequest.Model.CaseString -> {
                append("model", model.value)
              }
              is CreateTranscriptionRequest.Model.CaseEnum -> {
                append("model", model.value)
              }
            }
            if (language != null) {
              append("language", language)
            }
            if (prompt != null) {
              append("prompt", prompt)
            }
            if (responseFormat != null) {
              append("response_format", responseFormat.value)
            }
            if (temperature != null) {
              append("temperature", temperature)
            }
            if (include != null) {
              include.forEach {
                append("include", it.value)
              }
            }
            if (timestampGranularities != null) {
              timestampGranularities.forEach {
                append("timestamp_granularities", it.value)
              }
            }
            if (stream != null) {
              append("stream", stream)
            }
            if (chunkingStrategy != null) {
              when (chunkingStrategy) {
                is CreateTranscriptionRequest.ChunkingStrategy.Auto -> {
                  append("chunking_strategy", chunkingStrategy.value)
                }
                else -> {
                  append("chunking_strategy", Json.encodeToString<CreateTranscriptionRequest.ChunkingStrategy>(chunkingStrategy))
                }
              }
            }
            if (knownSpeakerNames != null) {
              knownSpeakerNames.forEach {
                append("known_speaker_names", it)
              }
            }
            if (knownSpeakerReferences != null) {
              knownSpeakerReferences.forEach {
                append("known_speaker_references", it)
              }
            }
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun textEventStreamFiles(
        `file`: FilePart,
        model: CreateTranscriptionRequest.Model,
        language: String? = null,
        prompt: String? = null,
        responseFormat: AudioResponseFormat? = null,
        temperature: Double? = null,
        include: List<TranscriptionInclude>? = null,
        timestampGranularities: List<CreateTranscriptionRequest.TimestampGranularities>? = null,
        stream: Boolean? = null,
        chunkingStrategy: CreateTranscriptionRequest.ChunkingStrategy? = null,
        knownSpeakerNames: List<String>? = null,
        knownSpeakerReferences: List<String>? = null,
      ): CreateTranscriptionResponseStreamEvent {
        val response = __client.post("audio/transcriptions") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType("text", "event-stream"))
          setBody(MultiPartFormDataContent(formData {
            file.appendTo(this, "file")
            when (model) {
              is CreateTranscriptionRequest.Model.CaseString -> {
                append("model", model.value)
              }
              is CreateTranscriptionRequest.Model.CaseEnum -> {
                append("model", model.value)
              }
            }
            if (language != null) {
              append("language", language)
            }
            if (prompt != null) {
              append("prompt", prompt)
            }
            if (responseFormat != null) {
              append("response_format", responseFormat.value)
            }
            if (temperature != null) {
              append("temperature", temperature)
            }
            if (include != null) {
              include.forEach {
                append("include", it.value)
              }
            }
            if (timestampGranularities != null) {
              timestampGranularities.forEach {
                append("timestamp_granularities", it.value)
              }
            }
            if (stream != null) {
              append("stream", stream)
            }
            if (chunkingStrategy != null) {
              when (chunkingStrategy) {
                is CreateTranscriptionRequest.ChunkingStrategy.Auto -> {
                  append("chunking_strategy", chunkingStrategy.value)
                }
                else -> {
                  append("chunking_strategy", Json.encodeToString<CreateTranscriptionRequest.ChunkingStrategy>(chunkingStrategy))
                }
              }
            }
            if (knownSpeakerNames != null) {
              knownSpeakerNames.forEach {
                append("known_speaker_names", it)
              }
            }
            if (knownSpeakerReferences != null) {
              knownSpeakerReferences.forEach {
                append("known_speaker_references", it)
              }
            }
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = JsonResponse.Serializer::class)
      public sealed interface JsonResponse {
        @Serializable
        @JvmInline
        public value class CaseCreateTranscriptionResponseJson(
          public val `value`: CreateTranscriptionResponseJson,
        ) : JsonResponse

        @Serializable
        @JvmInline
        public value class CaseCreateTranscriptionResponseDiarizedJson(
          public val `value`: CreateTranscriptionResponseDiarizedJson,
        ) : JsonResponse

        @Serializable
        @JvmInline
        public value class CaseCreateTranscriptionResponseVerboseJson(
          public val `value`: CreateTranscriptionResponseVerboseJson,
        ) : JsonResponse

        public object Serializer : KSerializer<JsonResponse> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.openai.api.Audio.Transcriptions.Post.JsonResponse", PolymorphicKind.SEALED) {
            element("CaseCreateTranscriptionResponseJson", CreateTranscriptionResponseJson.serializer().descriptor)
            element("CaseCreateTranscriptionResponseDiarizedJson", CreateTranscriptionResponseDiarizedJson.serializer().descriptor)
            element("CaseCreateTranscriptionResponseVerboseJson", CreateTranscriptionResponseVerboseJson.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): JsonResponse {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): JsonResponse? = when {
              admitsCreateTranscriptionResponseDiarizedJson(value, json, exact) -> CaseCreateTranscriptionResponseDiarizedJson(json.decodeCase("Audio.Transcriptions.Post.JsonResponse", "CaseCreateTranscriptionResponseDiarizedJson", CreateTranscriptionResponseDiarizedJson.serializer(), value))
              admitsCreateTranscriptionResponseVerboseJson(value, json, exact) -> CaseCreateTranscriptionResponseVerboseJson(json.decodeCase("Audio.Transcriptions.Post.JsonResponse", "CaseCreateTranscriptionResponseVerboseJson", CreateTranscriptionResponseVerboseJson.serializer(), value))
              admitsCreateTranscriptionResponseJson(value, json, exact) -> CaseCreateTranscriptionResponseJson(json.decodeCase("Audio.Transcriptions.Post.JsonResponse", "CaseCreateTranscriptionResponseJson", CreateTranscriptionResponseJson.serializer(), value))
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "task" in value -> when {
                admitsCreateTranscriptionResponseDiarizedJson(value, json, true) -> CaseCreateTranscriptionResponseDiarizedJson(json.decodeCase("Audio.Transcriptions.Post.JsonResponse", "CaseCreateTranscriptionResponseDiarizedJson", CreateTranscriptionResponseDiarizedJson.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsCreateTranscriptionResponseDiarizedJson(value, json, false) -> CaseCreateTranscriptionResponseDiarizedJson(json.decodeCase("Audio.Transcriptions.Post.JsonResponse", "CaseCreateTranscriptionResponseDiarizedJson", CreateTranscriptionResponseDiarizedJson.serializer(), value))
                  else -> admitted(false) ?: CaseCreateTranscriptionResponseDiarizedJson(json.decodeCase("Audio.Transcriptions.Post.JsonResponse", "CaseCreateTranscriptionResponseDiarizedJson", CreateTranscriptionResponseDiarizedJson.serializer(), value))
                }
              }
              "language" in value -> when {
                admitsCreateTranscriptionResponseVerboseJson(value, json, true) -> CaseCreateTranscriptionResponseVerboseJson(json.decodeCase("Audio.Transcriptions.Post.JsonResponse", "CaseCreateTranscriptionResponseVerboseJson", CreateTranscriptionResponseVerboseJson.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsCreateTranscriptionResponseVerboseJson(value, json, false) -> CaseCreateTranscriptionResponseVerboseJson(json.decodeCase("Audio.Transcriptions.Post.JsonResponse", "CaseCreateTranscriptionResponseVerboseJson", CreateTranscriptionResponseVerboseJson.serializer(), value))
                  else -> admitted(false) ?: CaseCreateTranscriptionResponseVerboseJson(json.decodeCase("Audio.Transcriptions.Post.JsonResponse", "CaseCreateTranscriptionResponseVerboseJson", CreateTranscriptionResponseVerboseJson.serializer(), value))
                }
              }
              else -> when {
                admitsCreateTranscriptionResponseJson(value, json, true) -> CaseCreateTranscriptionResponseJson(json.decodeCase("Audio.Transcriptions.Post.JsonResponse", "CaseCreateTranscriptionResponseJson", CreateTranscriptionResponseJson.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsCreateTranscriptionResponseJson(value, json, false) -> CaseCreateTranscriptionResponseJson(json.decodeCase("Audio.Transcriptions.Post.JsonResponse", "CaseCreateTranscriptionResponseJson", CreateTranscriptionResponseJson.serializer(), value))
                  else -> admitted(false) ?: CaseCreateTranscriptionResponseJson(json.decodeCase("Audio.Transcriptions.Post.JsonResponse", "CaseCreateTranscriptionResponseJson", CreateTranscriptionResponseJson.serializer(), value))
                }
              }
            }
          }

          override fun serialize(encoder: Encoder, `value`: JsonResponse) {
            when(value) {
              is CaseCreateTranscriptionResponseJson -> encoder.encodeSerializableValue(CreateTranscriptionResponseJson.serializer(), value.value)
              is CaseCreateTranscriptionResponseDiarizedJson -> encoder.encodeSerializableValue(CreateTranscriptionResponseDiarizedJson.serializer(), value.value)
              is CaseCreateTranscriptionResponseVerboseJson -> encoder.encodeSerializableValue(CreateTranscriptionResponseVerboseJson.serializer(), value.value)
            }
          }
        }
      }
    }
  }

  public class Translations internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        `file`: ByteArray,
        model: CreateTranslationRequest.Model,
        prompt: String? = null,
        responseFormat: CreateTranslationRequest.ResponseFormat? = null,
        temperature: Double? = null,
      ): Response {
        val response = __client.post("audio/translations") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            append("file", file)
            when (model) {
              is CreateTranslationRequest.Model.CaseString -> {
                append("model", model.value)
              }
              is CreateTranslationRequest.Model.Whisper1 -> {
                append("model", model.value)
              }
            }
            if (prompt != null) {
              append("prompt", prompt)
            }
            if (responseFormat != null) {
              append("response_format", responseFormat.value)
            }
            if (temperature != null) {
              append("temperature", temperature)
            }
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun multipartFiles(
        `file`: FilePart,
        model: CreateTranslationRequest.Model,
        prompt: String? = null,
        responseFormat: CreateTranslationRequest.ResponseFormat? = null,
        temperature: Double? = null,
      ): Response {
        val response = __client.post("audio/translations") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            file.appendTo(this, "file")
            when (model) {
              is CreateTranslationRequest.Model.CaseString -> {
                append("model", model.value)
              }
              is CreateTranslationRequest.Model.Whisper1 -> {
                append("model", model.value)
              }
            }
            if (prompt != null) {
              append("prompt", prompt)
            }
            if (responseFormat != null) {
              append("response_format", responseFormat.value)
            }
            if (temperature != null) {
              append("temperature", temperature)
            }
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CaseCreateTranslationResponseJson(
          public val `value`: CreateTranslationResponseJson,
        ) : Response

        @Serializable
        @JvmInline
        public value class CaseCreateTranslationResponseVerboseJson(
          public val `value`: CreateTranslationResponseVerboseJson,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.openai.api.Audio.Translations.Post.Response", PolymorphicKind.SEALED) {
            element("CaseCreateTranslationResponseJson", CreateTranslationResponseJson.serializer().descriptor)
            element("CaseCreateTranslationResponseVerboseJson", CreateTranslationResponseVerboseJson.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "language" in value -> when {
                admitsCreateTranslationResponseVerboseJson(value, json, true) -> CaseCreateTranslationResponseVerboseJson(json.decodeCase("Audio.Translations.Post.Response", "CaseCreateTranslationResponseVerboseJson", CreateTranslationResponseVerboseJson.serializer(), value))
                admitsCreateTranslationResponseJson(value, json, true) -> CaseCreateTranslationResponseJson(json.decodeCase("Audio.Translations.Post.Response", "CaseCreateTranslationResponseJson", CreateTranslationResponseJson.serializer(), value))
                admitsCreateTranslationResponseVerboseJson(value, json, false) -> CaseCreateTranslationResponseVerboseJson(json.decodeCase("Audio.Translations.Post.Response", "CaseCreateTranslationResponseVerboseJson", CreateTranslationResponseVerboseJson.serializer(), value))
                admitsCreateTranslationResponseJson(value, json, false) -> CaseCreateTranslationResponseJson(json.decodeCase("Audio.Translations.Post.Response", "CaseCreateTranslationResponseJson", CreateTranslationResponseJson.serializer(), value))
                else -> CaseCreateTranslationResponseVerboseJson(json.decodeCase("Audio.Translations.Post.Response", "CaseCreateTranslationResponseVerboseJson", CreateTranslationResponseVerboseJson.serializer(), value))
              }
              else -> when {
                admitsCreateTranslationResponseJson(value, json, true) -> CaseCreateTranslationResponseJson(json.decodeCase("Audio.Translations.Post.Response", "CaseCreateTranslationResponseJson", CreateTranslationResponseJson.serializer(), value))
                admitsCreateTranslationResponseVerboseJson(value, json, true) -> CaseCreateTranslationResponseVerboseJson(json.decodeCase("Audio.Translations.Post.Response", "CaseCreateTranslationResponseVerboseJson", CreateTranslationResponseVerboseJson.serializer(), value))
                admitsCreateTranslationResponseJson(value, json, false) -> CaseCreateTranslationResponseJson(json.decodeCase("Audio.Translations.Post.Response", "CaseCreateTranslationResponseJson", CreateTranslationResponseJson.serializer(), value))
                admitsCreateTranslationResponseVerboseJson(value, json, false) -> CaseCreateTranslationResponseVerboseJson(json.decodeCase("Audio.Translations.Post.Response", "CaseCreateTranslationResponseVerboseJson", CreateTranslationResponseVerboseJson.serializer(), value))
                else -> CaseCreateTranslationResponseJson(json.decodeCase("Audio.Translations.Post.Response", "CaseCreateTranslationResponseJson", CreateTranslationResponseJson.serializer(), value))
              }
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseCreateTranslationResponseJson -> encoder.encodeSerializableValue(CreateTranslationResponseJson.serializer(), value.value)
              is CaseCreateTranslationResponseVerboseJson -> encoder.encodeSerializableValue(CreateTranslationResponseVerboseJson.serializer(), value.value)
            }
          }
        }
      }
    }
  }

  public class VoiceConsents internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public fun consentId(consentId: String): ConsentIdPath = ConsentIdPath(__client, consentId)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(after: String? = null, limit: Long? = null): VoiceConsentListResource {
        val response = __client.get("audio/voice_consents") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (after != null) {
            this.url.encodedParameters.append("after", after.encodeURLParameter())
          }
          if (limit != null) {
            this.url.encodedParameters.append("limit", limit.toString())
          }
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        name: String,
        recording: ByteArray,
        language: String,
      ): VoiceConsentResource {
        val response = __client.post("audio/voice_consents") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            append("name", name)
            append("recording", recording)
            append("language", language)
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun multipartFiles(
        name: String,
        recording: FilePart,
        language: String,
      ): VoiceConsentResource {
        val response = __client.post("audio/voice_consents") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            append("name", name)
            recording.appendTo(this, "recording")
            append("language", language)
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class ConsentIdPath internal constructor(
      private val __client: HttpClient,
      private val _consentId: String,
    ) {
      public val delete: Delete = Delete(__client, _consentId)

      public val `get`: Get = Get(__client, _consentId)

      public val post: Post = Post(__client, _consentId)

      public class Delete internal constructor(
        private val __client: HttpClient,
        private val _consentId: String,
      ) {
        public suspend operator fun invoke(): VoiceConsentDeletedResource {
          val response = __client.delete("audio/voice_consents/${checkedPathSegment(this._consentId.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _consentId: String,
      ) {
        public suspend operator fun invoke(): VoiceConsentResource {
          val response = __client.get("audio/voice_consents/${checkedPathSegment(this._consentId.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Post internal constructor(
        private val __client: HttpClient,
        private val _consentId: String,
      ) {
        public suspend operator fun invoke(body: UpdateVoiceConsentRequest): VoiceConsentResource {
          val response = __client.post("audio/voice_consents/${checkedPathSegment(this._consentId.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            contentType(ContentType.Application.Json)
            setBody(body)
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }
    }
  }

  public class Voices internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        name: String,
        audioSample: ByteArray,
        consent: String,
      ): VoiceResource {
        val response = __client.post("audio/voices") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            append("name", name)
            append("audio_sample", audioSample)
            append("consent", consent)
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun multipartFiles(
        name: String,
        audioSample: FilePart,
        consent: String,
      ): VoiceResource {
        val response = __client.post("audio/voices") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            append("name", name)
            audioSample.appendTo(this, "audio_sample")
            append("consent", consent)
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
