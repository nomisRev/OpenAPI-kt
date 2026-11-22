package io.github.nomisrev.render.test.client.`inline`.body.composite

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.Boolean
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class Attestations internal constructor(
  private val __client: HttpClient,
) {
  public val deleteRequest: DeleteRequest = DeleteRequest(__client)

  public class DeleteRequest internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(body: SubjectDigestsStrings) {
        val response = __client.post("attestations/delete-request") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      public suspend operator fun invoke(body: AttestationIdsLongs) {
        val response = __client.post("attestations/delete-request") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @Serializable
      public data class SubjectDigestsStrings(
        @SerialName("subject_digests")
        public val subjectDigests: List<String>,
      )

      @Serializable
      public data class AttestationIdsLongs(
        @SerialName("attestation_ids")
        public val attestationIds: List<Long>,
      )
    }
  }
}

internal fun admitsAttestations_DeleteRequest_Post_SubjectDigestsStrings(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["subject_digests"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> key == "subject_digests" }

internal fun admitsAttestations_DeleteRequest_Post_AttestationIdsLongs(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["attestation_ids"]) { property -> (property as? JsonArray)?.all { item -> admitsLong(item, exact) } == true }
  && admitsKeys(value, json) { key -> key == "attestation_ids" }
