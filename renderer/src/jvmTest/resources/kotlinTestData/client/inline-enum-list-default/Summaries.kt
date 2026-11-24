package io.github.nomisrev.render.test.client.`inline`.`enum`.list.default

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Summaries internal constructor(
  private val __client: HttpClient,
) {
  public val imagetags: Imagetags = Imagetags(__client)

  public class Imagetags internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(imageStatus: List<ImageStatus>? = listOf(ImageStatus.Active)) {
        val response = __client.get("summaries/imagetags") {
          imageStatus?.forEach { this.url.encodedParameters.append("image_status", it.value.encodeURLParameter()) }
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @Serializable
      public enum class ImageStatus(
        public val `value`: String,
      ) {
        @SerialName("all")
        All("all"),
        @SerialName("active")
        Active("active"),
        @SerialName("deleting")
        Deleting("deleting"),
        ;
      }
    }
  }
}
