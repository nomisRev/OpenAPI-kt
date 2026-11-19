package io.github.nomisrev.render.test.client.nullable.item.parameters.oas30

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.cookie
import io.ktor.http.encodeURLParameter
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Search internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      tags: List<String?>? = null,
      ids: List<Long?>? = null,
      statuses: List<Status?>? = null,
      levels: List<Levels?>? = null,
      counts: List<Count?>? = null,
      filter: Map<String, String?>? = null,
      labels: Labels? = null,
      xTags: List<String?>? = null,
      xFilter: Map<String, Long?>? = null,
      session: List<Long?>? = null,
    ) {
      val response = __client.get("search") {
        tags.orEmpty().filterNotNull().forEach { this.url.encodedParameters.append("tags", it.encodeURLParameter()) }
        if (ids.orEmpty().filterNotNull().isNotEmpty()) {
          this.url.encodedParameters.append("ids", ids.orEmpty().filterNotNull().joinToString(","))
        }
        statuses.orEmpty().filterNotNull().forEach { this.url.encodedParameters.append("statuses", it.value.encodeURLParameter()) }
        if (levels.orEmpty().filterNotNull().isNotEmpty()) {
          this.url.encodedParameters.append("levels", levels.orEmpty().filterNotNull().joinToString("%20") { it.value.encodeURLParameter() })
        }
        if (counts.orEmpty().filterNotNull().isNotEmpty()) {
          this.url.encodedParameters.append("counts", counts.orEmpty().filterNotNull().joinToString("%7C") { it.value.toString() })
        }
        filter.orEmpty().entries.mapNotNull { entry -> entry.value?.let { entry.key to it } }.toMap().forEach { this.url.encodedParameters.append(it.key.encodeURLParameter(), it.value.encodeURLParameter()) }
        if (labels != null) {
          labels.items.filterNotNull().forEach { this.url.encodedParameters.append("labels", it.encodeURLParameter()) }
        }
        if (xTags.orEmpty().filterNotNull().isNotEmpty()) {
          `header`("X-Tags", xTags.orEmpty().filterNotNull().joinToString(","))
        }
        if (xFilter.orEmpty().entries.mapNotNull { entry -> entry.value?.let { entry.key to it } }.toMap().isNotEmpty()) {
          `header`("X-Filter", xFilter.orEmpty().entries.mapNotNull { entry -> entry.value?.let { entry.key to it } }.toMap().entries.joinToString(",") { "${it.key},${it.value}" })
        }
        session.orEmpty().filterNotNull().forEach { cookie("session", it.toString()) }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    public enum class Levels(
      public val `value`: String,
    ) {
      @SerialName("low")
      Low("low"),
      @SerialName("high")
      High("high"),
      ;
    }
  }
}
