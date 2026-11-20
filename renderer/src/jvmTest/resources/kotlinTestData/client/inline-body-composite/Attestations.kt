package io.github.nomisrev.render.test.client.`inline`.body.composite

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
