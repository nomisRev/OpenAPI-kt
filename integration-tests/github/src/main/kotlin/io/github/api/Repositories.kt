package io.github.api

import io.github.model.BasicError
import io.github.model.IssueFieldValue
import io.github.model.MinimalRepository
import io.github.model.ScimError
import io.github.model.ValidationError
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlin.Double
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

public class Repositories internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public fun repositoryId(repositoryId: Long): RepositoryIdPath = RepositoryIdPath(__client, repositoryId)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(since: Long? = null): Response {
      val response = __client.get("repositories") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        if (since != null) {
          this.url.encodedParameters.append("since", since.toString())
        }
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        304 -> Response.NotModified
        422 -> Response.UnprocessableEntity(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      public data class Ok(
        public val `value`: List<MinimalRepository>,
      ) : Response

      public data object NotModified : Response

      public data class UnprocessableEntity(
        public val `value`: ValidationError,
      ) : Response
    }
  }

  public class RepositoryIdPath internal constructor(
    private val __client: HttpClient,
    private val _repositoryId: Long,
  ) {
    public val issues: Issues = Issues(__client, _repositoryId)

    public class Issues internal constructor(
      private val __client: HttpClient,
      private val _repositoryId: Long,
    ) {
      public fun issueNumber(issueNumber: Long): IssueNumberPath = IssueNumberPath(__client, _repositoryId, issueNumber)

      public class IssueNumberPath internal constructor(
        private val __client: HttpClient,
        private val _repositoryId: Long,
        private val _issueNumber: Long,
      ) {
        public val issueFieldValues: IssueFieldValues =
            IssueFieldValues(__client, _repositoryId, _issueNumber)

        public class IssueFieldValues internal constructor(
          private val __client: HttpClient,
          private val _repositoryId: Long,
          private val _issueNumber: Long,
        ) {
          public val post: Post = Post(__client, _repositoryId, _issueNumber)

          public val put: Put = Put(__client, _repositoryId, _issueNumber)

          public fun issueFieldId(issueFieldId: Long): IssueFieldIdPath = IssueFieldIdPath(__client, _repositoryId, _issueNumber, issueFieldId)

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _repositoryId: Long,
            private val _issueNumber: Long,
          ) {
            public suspend operator fun invoke(issueFieldValues: List<IssueFieldValues>? = null): Response {
              val response = __client.post("repositories/${this._repositoryId}/issues/${this._issueNumber}/issue-field-values") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                `header`(HttpHeaders.Accept, ContentType("application", "scim+json").withParameter("q", "0.9"))
                contentType(ContentType.Application.Json)
                setBody(Body(issueFieldValues = issueFieldValues))
              }
              return when (response.status.value) {
                200 -> Response.Ok(response.body())
                400 -> run {
                  val ct = response.contentType()
                  when {
                    ct?.match(ContentType.Application.Json) == true -> Response.JsonBadRequest(response.body())
                    ct?.match(ContentType("application", "scim+json")) == true -> Response.ScimJsonBadRequest(response.body())
                    else -> Response.JsonBadRequest(response.body())
                  }
                }
                403 -> Response.Forbidden(response.body())
                404 -> Response.NotFound(response.body())
                422 -> Response.UnprocessableEntity(response.body())
                503 -> response.body<Response.ServiceUnavailable>()
                else -> throw ResponseException(response, "")
              }
            }

            @Serializable
            public data class IssueFieldValues(
              @SerialName("field_id")
              public val fieldId: Long,
              public val `value`: Value,
            ) {
              /**
               * The value to set for the field. The type depends on the field's data type:
               * - For text fields: provide a string value
               * - For single_select fields: provide the option name as a string (must match an existing option)
               * - For number fields: provide a numeric value
               * - For date fields: provide an ISO 8601 date string
               */
              @Serializable(with = Value.Serializer::class)
              public sealed interface Value {
                @Serializable
                @JvmInline
                public value class CaseString(
                  public val `value`: String,
                ) : Value

                @Serializable
                @JvmInline
                public value class CaseDouble(
                  public val `value`: Double,
                ) : Value

                public object Serializer : KSerializer<Value> {
                  @OptIn(
                    InternalSerializationApi::class,
                    ExperimentalSerializationApi::class,
                  )
                  override val descriptor: SerialDescriptor =
                      buildSerialDescriptor("io.github.api.Repositories.RepositoryIdPath.Issues.IssueNumberPath.IssueFieldValues.Post.IssueFieldValues.Value", PolymorphicKind.SEALED) {
                    element("CaseString", String.serializer().descriptor)
                    element("CaseDouble", Double.serializer().descriptor)
                  }

                  override fun deserialize(decoder: Decoder): Value {
                    val value = decoder.decodeSerializableValue(JsonElement.serializer())
                    val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
                    return when {
                      value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Repositories.RepositoryIdPath.Issues.IssueNumberPath.IssueFieldValues.Post.IssueFieldValues.Value", "CaseString", String.serializer(), value))
                      value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseDouble(json.decodeCase("Repositories.RepositoryIdPath.Issues.IssueNumberPath.IssueFieldValues.Post.IssueFieldValues.Value", "CaseDouble", Double.serializer(), value))
                      else -> throw UnionSerializationException(value, "expected a string or a number")
                    }
                  }

                  override fun serialize(encoder: Encoder, `value`: Value) {
                    when(value) {
                      is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
                      is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
                    }
                  }
                }
              }
            }

            @OptIn(ExperimentalSerializationApi::class)
            @Serializable
            internal data class Body(
              @SerialName("issue_field_values")
              @EncodeDefault(EncodeDefault.Mode.NEVER)
              public val issueFieldValues: List<IssueFieldValues>? = null,
            )

            public sealed interface Response {
              public data class Ok(
                public val `value`: List<IssueFieldValue>,
              ) : Response

              public data class JsonBadRequest(
                public val `value`: BasicError,
              ) : Response

              public data class ScimJsonBadRequest(
                public val `value`: ScimError,
              ) : Response

              public data class Forbidden(
                public val `value`: BasicError,
              ) : Response

              public data class NotFound(
                public val `value`: BasicError,
              ) : Response

              public data class UnprocessableEntity(
                public val `value`: ValidationError,
              ) : Response

              @OptIn(ExperimentalSerializationApi::class)
              @Serializable
              public data class ServiceUnavailable(
                @EncodeDefault(EncodeDefault.Mode.NEVER)
                public val code: String? = null,
                @EncodeDefault(EncodeDefault.Mode.NEVER)
                public val message: String? = null,
                @SerialName("documentation_url")
                @EncodeDefault(EncodeDefault.Mode.NEVER)
                public val documentationUrl: String? = null,
              ) : Response
            }
          }

          public class Put internal constructor(
            private val __client: HttpClient,
            private val _repositoryId: Long,
            private val _issueNumber: Long,
          ) {
            public suspend operator fun invoke(issueFieldValues: List<IssueFieldValues>? = null): Response {
              val response = __client.put("repositories/${this._repositoryId}/issues/${this._issueNumber}/issue-field-values") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                `header`(HttpHeaders.Accept, ContentType("application", "scim+json").withParameter("q", "0.9"))
                contentType(ContentType.Application.Json)
                setBody(Body(issueFieldValues = issueFieldValues))
              }
              return when (response.status.value) {
                200 -> Response.Ok(response.body())
                400 -> run {
                  val ct = response.contentType()
                  when {
                    ct?.match(ContentType.Application.Json) == true -> Response.JsonBadRequest(response.body())
                    ct?.match(ContentType("application", "scim+json")) == true -> Response.ScimJsonBadRequest(response.body())
                    else -> Response.JsonBadRequest(response.body())
                  }
                }
                403 -> Response.Forbidden(response.body())
                404 -> Response.NotFound(response.body())
                422 -> Response.UnprocessableEntity(response.body())
                503 -> response.body<Response.ServiceUnavailable>()
                else -> throw ResponseException(response, "")
              }
            }

            @Serializable
            public data class IssueFieldValues(
              @SerialName("field_id")
              public val fieldId: Long,
              public val `value`: Value,
            ) {
              /**
               * The value to set for the field. The type depends on the field's data type:
               * - For text fields: provide a string value
               * - For single_select fields: provide the option name as a string (must match an existing option)
               * - For number fields: provide a numeric value
               * - For date fields: provide an ISO 8601 date string
               */
              @Serializable(with = Value.Serializer::class)
              public sealed interface Value {
                @Serializable
                @JvmInline
                public value class CaseString(
                  public val `value`: String,
                ) : Value

                @Serializable
                @JvmInline
                public value class CaseDouble(
                  public val `value`: Double,
                ) : Value

                public object Serializer : KSerializer<Value> {
                  @OptIn(
                    InternalSerializationApi::class,
                    ExperimentalSerializationApi::class,
                  )
                  override val descriptor: SerialDescriptor =
                      buildSerialDescriptor("io.github.api.Repositories.RepositoryIdPath.Issues.IssueNumberPath.IssueFieldValues.Put.IssueFieldValues.Value", PolymorphicKind.SEALED) {
                    element("CaseString", String.serializer().descriptor)
                    element("CaseDouble", Double.serializer().descriptor)
                  }

                  override fun deserialize(decoder: Decoder): Value {
                    val value = decoder.decodeSerializableValue(JsonElement.serializer())
                    val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
                    return when {
                      value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Repositories.RepositoryIdPath.Issues.IssueNumberPath.IssueFieldValues.Put.IssueFieldValues.Value", "CaseString", String.serializer(), value))
                      value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseDouble(json.decodeCase("Repositories.RepositoryIdPath.Issues.IssueNumberPath.IssueFieldValues.Put.IssueFieldValues.Value", "CaseDouble", Double.serializer(), value))
                      else -> throw UnionSerializationException(value, "expected a string or a number")
                    }
                  }

                  override fun serialize(encoder: Encoder, `value`: Value) {
                    when(value) {
                      is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
                      is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
                    }
                  }
                }
              }
            }

            @OptIn(ExperimentalSerializationApi::class)
            @Serializable
            internal data class Body(
              @SerialName("issue_field_values")
              @EncodeDefault(EncodeDefault.Mode.NEVER)
              public val issueFieldValues: List<IssueFieldValues>? = null,
            )

            public sealed interface Response {
              public data class Ok(
                public val `value`: List<IssueFieldValue>,
              ) : Response

              public data class JsonBadRequest(
                public val `value`: BasicError,
              ) : Response

              public data class ScimJsonBadRequest(
                public val `value`: ScimError,
              ) : Response

              public data class Forbidden(
                public val `value`: BasicError,
              ) : Response

              public data class NotFound(
                public val `value`: BasicError,
              ) : Response

              public data class UnprocessableEntity(
                public val `value`: ValidationError,
              ) : Response

              @OptIn(ExperimentalSerializationApi::class)
              @Serializable
              public data class ServiceUnavailable(
                @EncodeDefault(EncodeDefault.Mode.NEVER)
                public val code: String? = null,
                @EncodeDefault(EncodeDefault.Mode.NEVER)
                public val message: String? = null,
                @SerialName("documentation_url")
                @EncodeDefault(EncodeDefault.Mode.NEVER)
                public val documentationUrl: String? = null,
              ) : Response
            }
          }

          public class IssueFieldIdPath internal constructor(
            private val __client: HttpClient,
            private val _repositoryId: Long,
            private val _issueNumber: Long,
            private val _issueFieldId: Long,
          ) {
            public val delete: Delete = Delete(__client, _repositoryId, _issueNumber, _issueFieldId)

            public class Delete internal constructor(
              private val __client: HttpClient,
              private val _repositoryId: Long,
              private val _issueNumber: Long,
              private val _issueFieldId: Long,
            ) {
              public suspend operator fun invoke(): Response {
                val response = __client.delete("repositories/${this._repositoryId}/issues/${this._issueNumber}/issue-field-values/${this._issueFieldId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                return when (response.status.value) {
                  204 -> Response.NoContent
                  403 -> Response.Forbidden(response.body())
                  404 -> Response.NotFound(response.body())
                  422 -> Response.UnprocessableEntity(response.body())
                  503 -> response.body<Response.ServiceUnavailable>()
                  else -> throw ResponseException(response, "")
                }
              }

              public sealed interface Response {
                public data object NoContent : Response

                public data class Forbidden(
                  public val `value`: BasicError,
                ) : Response

                public data class NotFound(
                  public val `value`: BasicError,
                ) : Response

                public data class UnprocessableEntity(
                  public val `value`: ValidationError,
                ) : Response

                @OptIn(ExperimentalSerializationApi::class)
                @Serializable
                public data class ServiceUnavailable(
                  @EncodeDefault(EncodeDefault.Mode.NEVER)
                  public val code: String? = null,
                  @EncodeDefault(EncodeDefault.Mode.NEVER)
                  public val message: String? = null,
                  @SerialName("documentation_url")
                  @EncodeDefault(EncodeDefault.Mode.NEVER)
                  public val documentationUrl: String? = null,
                ) : Response
              }
            }
          }
        }
      }
    }
  }
}
