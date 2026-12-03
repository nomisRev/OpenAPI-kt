package io.github.api

import io.github.model.BasicError
import io.github.model.Enterprise
import io.github.model.SimpleUser
import io.github.model.ValidationErrorSimple
import io.github.model.admitsEnterprise
import io.github.model.admitsSimpleUser
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLParameter
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.Set
import kotlin.jvm.JvmInline
import kotlin.time.Instant
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject

public class AppManifests internal constructor(
  private val __client: HttpClient,
) {
  public fun code(code: String): CodePath = CodePath(__client, code)

  public class CodePath internal constructor(
    private val __client: HttpClient,
    private val _code: String,
  ) {
    public val conversions: Conversions = Conversions(__client, _code)

    public class Conversions internal constructor(
      private val __client: HttpClient,
      private val _code: String,
    ) {
      public val post: Post = Post(__client, _code)

      public class Post internal constructor(
        private val __client: HttpClient,
        private val _code: String,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.post("app-manifests/${checkedPathSegment(this._code.encodeURLParameter())}/conversions") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            201 -> response.body<Response.Created>()
            404 -> Response.NotFound(response.body())
            422 -> Response.UnprocessableEntity(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          /**
           * GitHub apps are a new way to extend GitHub. They can be installed directly on organizations and user accounts and granted access to specific repositories. They come with granular permissions and built-in webhooks. GitHub apps are first class actors within GitHub.
           */
          @OptIn(ExperimentalSerializationApi::class)
          @KeepGeneratedSerializer
          @Serializable(with = Created.Serializer::class)
          public data class Created(
            public val id: Long,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val slug: String? = null,
            @SerialName("node_id")
            public val nodeId: String,
            @SerialName("client_id")
            public val clientId: String,
            public val owner: Owner,
            public val name: String,
            public val description: String?,
            @SerialName("external_url")
            public val externalUrl: String,
            @SerialName("html_url")
            public val htmlUrl: String,
            @SerialName("created_at")
            public val createdAt: Instant,
            @SerialName("updated_at")
            public val updatedAt: Instant,
            public val permissions: Permissions,
            public val events: List<String>,
            @SerialName("installations_count")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val installationsCount: Long? = null,
            @SerialName("client_secret")
            public val clientSecret: String,
            @SerialName("webhook_secret")
            public val webhookSecret: String?,
            public val pem: String,
            public val additional: JsonObject? = null,
          ) : Response {
            @Serializable(with = Owner.Serializer::class)
            public sealed interface Owner {
              @Serializable
              @JvmInline
              public value class CaseSimpleUser(
                public val `value`: SimpleUser,
              ) : Owner

              @Serializable
              @JvmInline
              public value class CaseEnterprise(
                public val `value`: Enterprise,
              ) : Owner

              public object Serializer : KSerializer<Owner> {
                @OptIn(
                  InternalSerializationApi::class,
                  ExperimentalSerializationApi::class,
                )
                override val descriptor: SerialDescriptor =
                    buildSerialDescriptor("io.github.api.AppManifests.CodePath.Conversions.Post.Response.Created.Owner", PolymorphicKind.SEALED) {
                  element("CaseSimpleUser", SimpleUser.serializer().descriptor)
                  element("CaseEnterprise", Enterprise.serializer().descriptor)
                }

                override fun deserialize(decoder: Decoder): Owner {
                  val value = decoder.decodeSerializableValue(JsonElement.serializer())
                  val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
                  return when {
                    value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
                    "login" in value -> when {
                      admitsSimpleUser(value, json, true) -> CaseSimpleUser(json.decodeCase("AppManifests.CodePath.Conversions.Post.Response.Created.Owner", "CaseSimpleUser", SimpleUser.serializer(), value))
                      admitsEnterprise(value, json, true) -> CaseEnterprise(json.decodeCase("AppManifests.CodePath.Conversions.Post.Response.Created.Owner", "CaseEnterprise", Enterprise.serializer(), value))
                      admitsSimpleUser(value, json, false) -> CaseSimpleUser(json.decodeCase("AppManifests.CodePath.Conversions.Post.Response.Created.Owner", "CaseSimpleUser", SimpleUser.serializer(), value))
                      admitsEnterprise(value, json, false) -> CaseEnterprise(json.decodeCase("AppManifests.CodePath.Conversions.Post.Response.Created.Owner", "CaseEnterprise", Enterprise.serializer(), value))
                      else -> CaseSimpleUser(json.decodeCase("AppManifests.CodePath.Conversions.Post.Response.Created.Owner", "CaseSimpleUser", SimpleUser.serializer(), value))
                    }
                    "slug" in value -> when {
                      admitsEnterprise(value, json, true) -> CaseEnterprise(json.decodeCase("AppManifests.CodePath.Conversions.Post.Response.Created.Owner", "CaseEnterprise", Enterprise.serializer(), value))
                      admitsSimpleUser(value, json, true) -> CaseSimpleUser(json.decodeCase("AppManifests.CodePath.Conversions.Post.Response.Created.Owner", "CaseSimpleUser", SimpleUser.serializer(), value))
                      admitsEnterprise(value, json, false) -> CaseEnterprise(json.decodeCase("AppManifests.CodePath.Conversions.Post.Response.Created.Owner", "CaseEnterprise", Enterprise.serializer(), value))
                      admitsSimpleUser(value, json, false) -> CaseSimpleUser(json.decodeCase("AppManifests.CodePath.Conversions.Post.Response.Created.Owner", "CaseSimpleUser", SimpleUser.serializer(), value))
                      else -> CaseEnterprise(json.decodeCase("AppManifests.CodePath.Conversions.Post.Response.Created.Owner", "CaseEnterprise", Enterprise.serializer(), value))
                    }
                    else -> throw UnionSerializationException(value, "expected one of the keys [login, slug]")
                  }
                }

                override fun serialize(encoder: Encoder, `value`: Owner) {
                  when(value) {
                    is CaseSimpleUser -> encoder.encodeSerializableValue(SimpleUser.serializer(), value.value)
                    is CaseEnterprise -> encoder.encodeSerializableValue(Enterprise.serializer(), value.value)
                  }
                }
              }
            }

            /**
             * The set of permissions for the GitHub app
             */
            @OptIn(ExperimentalSerializationApi::class)
            @KeepGeneratedSerializer
            @Serializable(with = Permissions.Serializer::class)
            public data class Permissions(
              @EncodeDefault(EncodeDefault.Mode.NEVER)
              public val issues: String? = null,
              @EncodeDefault(EncodeDefault.Mode.NEVER)
              public val checks: String? = null,
              @EncodeDefault(EncodeDefault.Mode.NEVER)
              public val metadata: String? = null,
              @EncodeDefault(EncodeDefault.Mode.NEVER)
              public val contents: String? = null,
              @EncodeDefault(EncodeDefault.Mode.NEVER)
              public val deployments: String? = null,
              public val additional: Map<String, String>? = null,
            ) {
              public object Serializer : KSerializer<Permissions> {
                override val descriptor: SerialDescriptor = generatedSerializer().descriptor

                private val knownNames: Set<String> =
                    setOf("issues", "checks", "metadata", "contents", "deployments")

                override fun serialize(encoder: Encoder, `value`: Permissions) {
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
                      "Permissions.additional contains declared JSON property '" + it.key + "'"
                    }
                    content[it.key] = json.encodeToJsonElement(String.serializer(), it.value)
                  }
                  encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
                }

                override fun deserialize(decoder: Decoder): Permissions {
                  val json = (decoder as JsonDecoder).json
                  val element = decoder.decodeSerializableValue(JsonObject.serializer())
                  val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
                  val additional = (element - knownNames)
                    .mapValues { json.decodeFromJsonElement(String.serializer(), it.value) }
                    .ifEmpty { null }
                  return known.copy(additional = additional)
                }
              }
            }

            public object Serializer : KSerializer<Created> {
              override val descriptor: SerialDescriptor = generatedSerializer().descriptor

              private val knownNames: Set<String> =
                  setOf("id", "slug", "node_id", "client_id", "owner", "name", "description", "external_url", "html_url", "created_at", "updated_at", "permissions", "events", "installations_count", "client_secret", "webhook_secret", "pem")

              override fun serialize(encoder: Encoder, `value`: Created) {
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
                    "Created.additional contains declared JSON property '" + it.key + "'"
                  }
                  content[it.key] = it.value
                }
                encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
              }

              override fun deserialize(decoder: Decoder): Created {
                val json = (decoder as JsonDecoder).json
                val element = decoder.decodeSerializableValue(JsonObject.serializer())
                val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
                val additional = JsonObject(element - knownNames).ifEmpty { null }
                return known.copy(additional = additional)
              }
            }
          }

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response

          public data class UnprocessableEntity(
            public val `value`: ValidationErrorSimple,
          ) : Response
        }
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
