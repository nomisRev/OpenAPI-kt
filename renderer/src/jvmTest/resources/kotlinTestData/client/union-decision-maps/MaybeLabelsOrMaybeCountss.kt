package io.github.nomisrev.render.test.client.union.decision.maps

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`

public class MaybeLabelsOrMaybeCountss internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): MaybeLabelsOrMaybeCounts {
      val response = __client.get("maybeLabelsOrMaybeCountss")
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }
}
