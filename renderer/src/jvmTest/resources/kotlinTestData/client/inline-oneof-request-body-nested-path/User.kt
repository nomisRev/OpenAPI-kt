package io.github.nomisrev.render.test.client.`inline`.oneof.request.body.nested.path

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
import io.ktor.serialization.JsonConvertException
import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

public class User internal constructor(
  private val __client: HttpClient,
) {
  public val codespaces: Codespaces = Codespaces(__client)

  public class Codespaces internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(body: RepositoryIdAndRef): String {
        val response = __client.post("user/codespaces") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 201) throw ResponseException(response, "")
        return response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") }
      }

      public suspend operator fun invoke(body: PullRequest): String {
        val response = __client.post("user/codespaces") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 201) throw ResponseException(response, "")
        return response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") }
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class RepositoryIdAndRef(
        @SerialName("repository_id")
        public val repositoryId: Long,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val ref: String? = null,
      )

      @Serializable
      public data class PullRequest(
        @SerialName("pull_request")
        public val pullRequest: PullRequest,
      ) {
        @Serializable
        public data class PullRequest(
          @SerialName("pull_request_number")
          public val pullRequestNumber: Long,
          @SerialName("repository_id")
          public val repositoryId: Long,
        )
      }
    }
  }
}

internal fun admitsUser_Codespaces_Post_RepositoryIdAndRef(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["repository_id"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["ref"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "repository_id", "ref" -> true; else -> false } }

internal fun admitsUser_Codespaces_Post_PullRequest(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["pull_request"]) { property -> admitsUser_Codespaces_Post_PullRequest_PullRequest(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "pull_request" }

internal fun admitsUser_Codespaces_Post_PullRequest_PullRequest(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["pull_request_number"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["repository_id"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "pull_request_number", "repository_id" -> true; else -> false } }
