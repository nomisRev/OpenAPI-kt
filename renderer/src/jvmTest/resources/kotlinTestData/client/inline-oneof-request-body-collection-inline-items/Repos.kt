package io.github.nomisrev.render.test.client.`inline`.oneof.request.body.collection.`inline`.items

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmName
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

public class Repos internal constructor(
  private val __client: HttpClient,
) {
  public fun owner(owner: String): OwnerPath = OwnerPath(__client, owner)

  public class OwnerPath internal constructor(
    private val __client: HttpClient,
    private val _owner: String,
  ) {
    public fun repo(repo: String): RepoPath = RepoPath(__client, _owner, repo)

    public class RepoPath internal constructor(
      private val __client: HttpClient,
      private val _owner: String,
      private val _repo: String,
    ) {
      public val issues: Issues = Issues(__client, _owner, _repo)

      public class Issues internal constructor(
        private val __client: HttpClient,
        private val _owner: String,
        private val _repo: String,
      ) {
        public fun issueNumber(issueNumber: Long): IssueNumberPath = IssueNumberPath(__client, _owner, _repo, issueNumber)

        public class IssueNumberPath internal constructor(
          private val __client: HttpClient,
          private val _owner: String,
          private val _repo: String,
          private val _issueNumber: Long,
        ) {
          public val labels: Labels = Labels(__client, _owner, _repo, _issueNumber)

          public class Labels internal constructor(
            private val __client: HttpClient,
            private val _owner: String,
            private val _repo: String,
            private val _issueNumber: Long,
          ) {
            public val put: Put = Put(__client, _owner, _repo, _issueNumber)

            public class Put internal constructor(
              private val __client: HttpClient,
              private val _owner: String,
              private val _repo: String,
              private val _issueNumber: Long,
            ) {
              public suspend operator fun invoke(): List<Item> {
                val response = __client.put("repos/${checkedPathSegment(this._owner.encodeURLParameter())}/${checkedPathSegment(this._repo.encodeURLParameter())}/issues/${this._issueNumber}/labels") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }

              public suspend operator fun invoke(body: LabelsStrings): List<Item> {
                val response = __client.put("repos/${checkedPathSegment(this._owner.encodeURLParameter())}/${checkedPathSegment(this._repo.encodeURLParameter())}/issues/${this._issueNumber}/labels") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  contentType(ContentType.Application.Json)
                  setBody(body)
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }

              @JvmName("StringList")
              public suspend operator fun invoke(body: List<String>): List<Item> {
                val response = __client.put("repos/${checkedPathSegment(this._owner.encodeURLParameter())}/${checkedPathSegment(this._repo.encodeURLParameter())}/issues/${this._issueNumber}/labels") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  contentType(ContentType.Application.Json)
                  setBody(body)
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }

              public suspend operator fun invoke(body: LabelsNames): List<Item> {
                val response = __client.put("repos/${checkedPathSegment(this._owner.encodeURLParameter())}/${checkedPathSegment(this._repo.encodeURLParameter())}/issues/${this._issueNumber}/labels") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  contentType(ContentType.Application.Json)
                  setBody(body)
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }

              @JvmName("ItemList")
              public suspend operator fun invoke(body: List<Item>): List<Item> {
                val response = __client.put("repos/${checkedPathSegment(this._owner.encodeURLParameter())}/${checkedPathSegment(this._repo.encodeURLParameter())}/issues/${this._issueNumber}/labels") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  contentType(ContentType.Application.Json)
                  setBody(body)
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }

              public suspend operator fun invoke(body: String): List<Item> {
                val response = __client.put("repos/${checkedPathSegment(this._owner.encodeURLParameter())}/${checkedPathSegment(this._repo.encodeURLParameter())}/issues/${this._issueNumber}/labels") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  contentType(ContentType.Application.Json)
                  setBody(JsonPrimitive(body))
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }

              @OptIn(ExperimentalSerializationApi::class)
              @Serializable
              public data class LabelsStrings(
                @EncodeDefault(EncodeDefault.Mode.NEVER)
                public val labels: List<String>? = null,
              )

              @OptIn(ExperimentalSerializationApi::class)
              @Serializable
              public data class LabelsNames(
                @EncodeDefault(EncodeDefault.Mode.NEVER)
                public val labels: List<Name>? = null,
              ) {
                @Serializable
                public data class Name(
                  public val name: String,
                )
              }

              @Serializable
              public data class Item(
                public val name: String,
              )
            }
          }
        }
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}

internal fun admitsRepos_OwnerPath_RepoPath_Issues_IssueNumberPath_Labels_Put_LabelsStrings(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["labels"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> key == "labels" }

internal fun admitsRepos_OwnerPath_RepoPath_Issues_IssueNumberPath_Labels_Put_LabelsNames(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["labels"]) { property -> (property as? JsonArray)?.all { item -> admitsRepos_OwnerPath_RepoPath_Issues_IssueNumberPath_Labels_Put_LabelsNames_Name(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> key == "labels" }

internal fun admitsRepos_OwnerPath_RepoPath_Issues_IssueNumberPath_Labels_Put_LabelsNames_Name(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "name" }

internal fun admitsRepos_OwnerPath_RepoPath_Issues_IssueNumberPath_Labels_Put_Item(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "name" }
