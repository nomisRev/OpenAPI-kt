package io.github.nomisrev.render.test.client.expanded.path.parameter.types

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Reports internal constructor(
  private val __client: HttpClient,
) {
  public val daily: Daily = Daily(__client)

  public val weekly: Weekly = Weekly(__client)

  public class Daily internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(sort: Period.Get.Sort? = null) {
        val response = __client.get("reports/daily") {
          if (sort != null) {
            this.url.encodedParameters.append("sort", sort.value.encodeURLParameter())
          }
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class Weekly internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(sort: Period.Get.Sort? = null) {
        val response = __client.get("reports/weekly") {
          if (sort != null) {
            this.url.encodedParameters.append("sort", sort.value.encodeURLParameter())
          }
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public object Period {
    public object Get {
      @Serializable
      public enum class Sort(
        public val `value`: String,
      ) {
        @SerialName("asc")
        Asc("asc"),
        @SerialName("desc")
        Desc("desc"),
        ;
      }
    }
  }
}
