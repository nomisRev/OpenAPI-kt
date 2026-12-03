package io.github.nomisrev.render.test.client.flattened.body.type.name

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlin.Boolean
import kotlin.Double
import kotlin.Long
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

public class Mappings internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.post("mappings") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 201) throw ResponseException(response, "")
      return response.body()
    }

    public suspend operator fun invoke(response: BodyResponse? = null): Response {
      val response = __client.post("mappings") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        contentType(ContentType.Application.Json)
        setBody(Body(response = response))
      }
      if (response.status.value != 201) throw ResponseException(response, "")
      return response.body()
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class BodyResponse(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val delay: Delay? = null,
    ) {
      @Serializable(with = Delay.Serializer::class)
      public sealed interface Delay {
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Lognormal(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val median: Double? = null,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val type: Type? = null,
        ) : Delay {
          @Serializable
          public enum class Type(
            public val `value`: String,
          ) {
            @SerialName("lognormal")
            Lognormal("lognormal"),
            ;
          }
        }

        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Uniform(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val lower: Long? = null,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val type: Type? = null,
        ) : Delay {
          @Serializable
          public enum class Type(
            public val `value`: String,
          ) {
            @SerialName("uniform")
            Uniform("uniform"),
            ;
          }
        }

        public object Serializer : KSerializer<Delay> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.flattened.body.type.name.Mappings.Post.BodyResponse.Delay", PolymorphicKind.SEALED) {
            element("Lognormal", Lognormal.serializer().descriptor)
            element("Uniform", Uniform.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Delay {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "median" in value -> when {
                admitsMappings_Post_BodyResponse_Delay_Lognormal(value, json, true) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
                admitsMappings_Post_BodyResponse_Delay_Uniform(value, json, true) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Uniform", Uniform.serializer(), value)
                admitsMappings_Post_BodyResponse_Delay_Lognormal(value, json, false) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
                admitsMappings_Post_BodyResponse_Delay_Uniform(value, json, false) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Uniform", Uniform.serializer(), value)
                else -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
              }
              "lower" in value -> when {
                admitsMappings_Post_BodyResponse_Delay_Uniform(value, json, true) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Uniform", Uniform.serializer(), value)
                admitsMappings_Post_BodyResponse_Delay_Lognormal(value, json, true) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
                admitsMappings_Post_BodyResponse_Delay_Uniform(value, json, false) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Uniform", Uniform.serializer(), value)
                admitsMappings_Post_BodyResponse_Delay_Lognormal(value, json, false) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
                else -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Uniform", Uniform.serializer(), value)
              }
              else -> when (val type = value["type"]) {
                null, JsonNull -> when {
                  admitsMappings_Post_BodyResponse_Delay_Lognormal(value, json, true) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
                  admitsMappings_Post_BodyResponse_Delay_Uniform(value, json, true) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Uniform", Uniform.serializer(), value)
                  admitsMappings_Post_BodyResponse_Delay_Lognormal(value, json, false) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
                  admitsMappings_Post_BodyResponse_Delay_Uniform(value, json, false) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Uniform", Uniform.serializer(), value)
                  else -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
                }
                else -> when {
                  !(type is JsonPrimitive && type.isString) -> throw UnionSerializationException(value, "expected 'type' to be a string")
                  else -> when (type.content) {
                    "lognormal" -> when {
                      admitsMappings_Post_BodyResponse_Delay_Lognormal(value, json, true) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
                      admitsMappings_Post_BodyResponse_Delay_Uniform(value, json, true) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Uniform", Uniform.serializer(), value)
                      admitsMappings_Post_BodyResponse_Delay_Lognormal(value, json, false) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
                      admitsMappings_Post_BodyResponse_Delay_Uniform(value, json, false) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Uniform", Uniform.serializer(), value)
                      else -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
                    }
                    "uniform" -> when {
                      admitsMappings_Post_BodyResponse_Delay_Uniform(value, json, true) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Uniform", Uniform.serializer(), value)
                      admitsMappings_Post_BodyResponse_Delay_Lognormal(value, json, true) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
                      admitsMappings_Post_BodyResponse_Delay_Uniform(value, json, false) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Uniform", Uniform.serializer(), value)
                      admitsMappings_Post_BodyResponse_Delay_Lognormal(value, json, false) -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Lognormal", Lognormal.serializer(), value)
                      else -> json.decodeCase("Mappings.Post.BodyResponse.Delay", "Uniform", Uniform.serializer(), value)
                    }
                    else -> throw UnionSerializationException(value, "expected 'type' to be one of [lognormal, uniform]")
                  }
                }
              }
            }
          }

          override fun serialize(encoder: Encoder, `value`: Delay) {
            when(value) {
              is Lognormal -> encoder.encodeSerializableValue(Lognormal.serializer(), value)
              is Uniform -> encoder.encodeSerializableValue(Uniform.serializer(), value)
            }
          }
        }
      }
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    internal data class Body(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val response: BodyResponse? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Response(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val id: String? = null,
    )
  }
}

internal fun admitsMappings_Post_BodyResponse_Delay_Lognormal(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["median"]) { property -> admitsDouble(property, json, exact) }
  && admitsOptionalEnum(value["type"], json, exact) { property -> admitsMappings_Post_BodyResponse_Delay_Lognormal_Type(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "median", "type" -> true; else -> false } }

internal fun admitsMappings_Post_BodyResponse_Delay_Lognormal_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Mappings.Post.BodyResponse.Delay.Lognormal.Type.serializer().descriptor)

internal fun admitsMappings_Post_BodyResponse_Delay_Uniform(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["lower"]) { property -> admitsLong(property, exact) }
  && admitsOptionalEnum(value["type"], json, exact) { property -> admitsMappings_Post_BodyResponse_Delay_Uniform_Type(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "lower", "type" -> true; else -> false } }

internal fun admitsMappings_Post_BodyResponse_Delay_Uniform_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Mappings.Post.BodyResponse.Delay.Uniform.Type.serializer().descriptor)
