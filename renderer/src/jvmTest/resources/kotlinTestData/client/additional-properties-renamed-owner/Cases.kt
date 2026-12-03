package io.github.nomisrev.render.test.client.additional.properties.renamed.owner

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlin.OptIn
import kotlin.String
import kotlin.collections.Map
import kotlin.collections.Set
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject

public class Cases internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.post("cases") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> response.body<Response.Ok>()
        else -> Response.Default(response.status, response.body())
      }
    }

    public sealed interface Response {
      @OptIn(ExperimentalSerializationApi::class)
      @KeepGeneratedSerializer
      @Serializable(with = Ok.Serializer::class)
      public data class Ok(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val x: String? = null,
        public val additional: Map<String, AdditionalProperties>? = null,
      ) : Response {
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class AdditionalProperties(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val a: String? = null,
        )

        public object Serializer : KSerializer<Ok> {
          override val descriptor: SerialDescriptor = generatedSerializer().descriptor

          private val knownNames: Set<String> = setOf("x")

          override fun serialize(encoder: Encoder, `value`: Ok) {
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
                "Ok.additional contains declared JSON property '" + it.key + "'"
              }
              content[it.key] = json.encodeToJsonElement(AdditionalProperties.serializer(), it.value)
            }
            encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
          }

          override fun deserialize(decoder: Decoder): Ok {
            val json = (decoder as JsonDecoder).json
            val element = decoder.decodeSerializableValue(JsonObject.serializer())
            val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
            val additional = (element - knownNames)
              .mapValues { json.decodeFromJsonElement(AdditionalProperties.serializer(), it.value) }
              .ifEmpty { null }
            return known.copy(additional = additional)
          }
        }
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class DefaultBody(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val m: String? = null,
      )

      public data class Default(
        public val status: HttpStatusCode,
        public val `value`: DefaultBody,
      ) : Response
    }
  }
}
