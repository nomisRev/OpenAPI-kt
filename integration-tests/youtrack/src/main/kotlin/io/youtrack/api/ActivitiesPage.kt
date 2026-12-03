package io.youtrack.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLParameter
import io.youtrack.model.ActivityCursorPage
import kotlin.Boolean
import kotlin.String

public class ActivitiesPage internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      categories: String? = null,
      reverse: Boolean? = null,
      start: String? = null,
      end: String? = null,
      author: String? = null,
      issueQuery: String? = null,
      cursor: String? = null,
      activityId: String? = null,
      fields: String? = null,
    ): ActivityCursorPage {
      val response = __client.get("activitiesPage") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        if (categories != null) {
          this.url.encodedParameters.append("categories", categories.encodeURLParameter())
        }
        if (reverse != null) {
          this.url.encodedParameters.append("reverse", reverse.toString())
        }
        if (start != null) {
          this.url.encodedParameters.append("start", start.encodeURLParameter())
        }
        if (end != null) {
          this.url.encodedParameters.append("end", end.encodeURLParameter())
        }
        if (author != null) {
          this.url.encodedParameters.append("author", author.encodeURLParameter())
        }
        if (issueQuery != null) {
          this.url.encodedParameters.append("issueQuery", issueQuery.encodeURLParameter())
        }
        if (cursor != null) {
          this.url.encodedParameters.append("cursor", cursor.encodeURLParameter())
        }
        if (activityId != null) {
          this.url.encodedParameters.append("activityId", activityId.encodeURLParameter())
        }
        if (fields != null) {
          this.url.encodedParameters.append("fields", fields.encodeURLParameter())
        }
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }
}
