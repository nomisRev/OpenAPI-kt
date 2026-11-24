package io.github.nomisrev.render.test.client.list.default

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.OptIn
import kotlin.collections.List
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate

public class Items internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    @OptIn(ExperimentalUuidApi::class)
    public suspend operator fun invoke(
      days: List<LocalDate>? = listOf(LocalDate.parse("2020-01-31")),
      moments: List<Instant>? = listOf(Instant.parse("2020-01-31T10:00:00Z")),
      ids: List<Uuid>? = listOf(Uuid.parse("123e4567-e89b-12d3-a456-426614174000")),
      states: List<State>? = listOf(State.Off),
      leap: List<LocalDate>? = null,
    ) {
      val response = __client.get("items") {
        days?.forEach { this.url.encodedParameters.append("days", it.toString().encodeURLParameter()) }
        moments?.forEach { this.url.encodedParameters.append("moments", it.toString().encodeURLParameter()) }
        ids?.forEach { this.url.encodedParameters.append("ids", it.toString()) }
        states?.forEach { this.url.encodedParameters.append("states", it.value.encodeURLParameter()) }
        leap?.forEach { this.url.encodedParameters.append("leap", it.toString().encodeURLParameter()) }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: Plan) {
      val response = __client.post("items") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
