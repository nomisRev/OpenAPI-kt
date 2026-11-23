package io.github.nomisrev.render.test.client.json.pointer.copied.schema

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.client.request.post
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Teams internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  @Serializable
  public enum class Rank(
    public val `value`: String,
  ) {
    @SerialName("high")
    High("high"),
    @SerialName("low")
    Low("low"),
    ;
  }

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(rank: Rank? = null) {
      val response = __client.get("teams") {
        if (rank != null) {
          this.url.encodedParameters.append("rank", rank.value.encodeURLParameter())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(rank: Rank? = null) {
      val response = __client.post("teams") {
        if (rank != null) {
          this.url.encodedParameters.append("rank", rank.value.encodeURLParameter())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
