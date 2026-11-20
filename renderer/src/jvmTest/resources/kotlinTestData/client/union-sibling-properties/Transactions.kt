package io.github.nomisrev.render.test.client.union.sibling.properties

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`

public class Transactions internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Transaction {
      val response = __client.get("transactions")
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }
}
