package io.github.nomisrev.render.test.client.list.default

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.Boolean
import kotlin.Long
import kotlin.String
import kotlin.collections.List

public class Unreadable internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      ids: List<Long>? = null,
      flags: List<Boolean>? = null,
      names: List<String>? = null,
      ok: List<Long>? = listOf(1L, 2L),
    ) {
      val response = __client.get("unreadable") {
        ids?.forEach { this.url.encodedParameters.append("ids", it.toString()) }
        flags?.forEach { this.url.encodedParameters.append("flags", it.toString()) }
        names?.forEach { this.url.encodedParameters.append("names", it.encodeURLParameter()) }
        ok?.forEach { this.url.encodedParameters.append("ok", it.toString()) }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
