package io.github.nomisrev.render.test.client.additional.properties.renamed.owner

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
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

public class Items internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): List<Item> {
      val response = __client.post("items") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    @OptIn(ExperimentalSerializationApi::class)
    @KeepGeneratedSerializer
    @Serializable(with = Item.Serializer::class)
    public data class Item(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val x: String? = null,
      public val additional: Map<String, AdditionalProperties>? = null,
    ) {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class AdditionalProperties(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val a: String? = null,
      )

      public object Serializer : KSerializer<Item> {
        override val descriptor: SerialDescriptor = generatedSerializer().descriptor

        private val knownNames: Set<String> = setOf("x")

        override fun serialize(encoder: Encoder, `value`: Item) {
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
              "Item.additional contains declared JSON property '" + it.key + "'"
            }
            content[it.key] = json.encodeToJsonElement(AdditionalProperties.serializer(), it.value)
          }
          encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
        }

        override fun deserialize(decoder: Decoder): Item {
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
  }
}
