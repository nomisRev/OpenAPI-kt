package io.github.nomisrev.render.test.client.list.default

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Scalar internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(sort: List<Sort>? = listOf(Sort.CreatedAt), tags: List<String>? = listOf("new")) {
      val response = __client.get("scalar") {
        sort?.forEach { this.url.encodedParameters.append("sort", it.value.encodeURLParameter()) }
        tags?.forEach { this.url.encodedParameters.append("tags", it.encodeURLParameter()) }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    public enum class Sort(
      public val `value`: String,
    ) {
      @SerialName("created_at")
      CreatedAt("created_at"),
      @SerialName("id")
      Id("id"),
      ;
    }
  }
}
