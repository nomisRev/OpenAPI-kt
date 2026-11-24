package io.github.nomisrev.render.test.client.`inline`.`enum`.list.default

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Required internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(license: List<License> = listOf(License.Commercial)) {
      val response = __client.get("required") {
        license.forEach { this.url.encodedParameters.append("license", it.value.encodeURLParameter()) }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    public enum class License(
      public val `value`: String,
    ) {
      @SerialName("commercial")
      Commercial("commercial"),
      @SerialName("editorial")
      Editorial("editorial"),
      ;
    }
  }
}
