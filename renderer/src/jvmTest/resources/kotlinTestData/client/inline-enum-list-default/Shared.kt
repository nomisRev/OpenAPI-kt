package io.github.nomisrev.render.test.client.`inline`.`enum`.list.default

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.client.request.delete
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Shared internal constructor(
  private val __client: HttpClient,
) {
  public val delete: Delete = Delete(__client)

  public val `get`: Get = Get(__client)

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

  public class Delete internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(sort: List<Sort>? = listOf(Sort.CreatedAt)) {
      val response = __client.delete("shared") {
        sort?.forEach { this.url.encodedParameters.append("sort", it.value.encodeURLParameter()) }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(sort: List<Sort>? = listOf(Sort.CreatedAt)) {
      val response = __client.get("shared") {
        sort?.forEach { this.url.encodedParameters.append("sort", it.value.encodeURLParameter()) }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
