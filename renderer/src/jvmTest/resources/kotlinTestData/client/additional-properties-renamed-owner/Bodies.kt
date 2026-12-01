package io.github.nomisrev.render.test.client.additional.properties.renamed.owner

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.Boolean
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject

public class Bodies internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: Open) {
      val response = __client.post("bodies") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
    }

    public suspend operator fun invoke(body: Closed) {
      val response = __client.post("bodies") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @KeepGeneratedSerializer
    @Serializable(with = Open.Serializer::class)
    public data class Open(
      public val y: String,
      public val additional: Map<String, AdditionalProperties>? = null,
    ) {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class AdditionalProperties(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val a: String? = null,
      )

      public object Serializer : KSerializer<Open> {
        override val descriptor: SerialDescriptor = generatedSerializer().descriptor

        private val knownNames: Set<String> = setOf("y")

        override fun serialize(encoder: Encoder, `value`: Open) {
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
              "Open.additional contains declared JSON property '" + it.key + "'"
            }
            content[it.key] = json.encodeToJsonElement(AdditionalProperties.serializer(), it.value)
          }
          encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
        }

        override fun deserialize(decoder: Decoder): Open {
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

    @Serializable
    public data class Closed(
      public val z: String,
    )
  }
}

internal fun admitsBodies_Post_Open(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["y"]) { property -> admitsString(property, json, exact) }
  && value.all { entry -> entry.key == "y" || admitsBodies_Post_Open_AdditionalProperties(entry.value, json, exact) }

internal fun admitsBodies_Post_Open_AdditionalProperties(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["a"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "a" }

internal fun admitsBodies_Post_Closed(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["z"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "z" }
