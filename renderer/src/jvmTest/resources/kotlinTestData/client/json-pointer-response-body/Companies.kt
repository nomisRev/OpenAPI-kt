package io.github.nomisrev.render.test.client.json.pointer.response.body

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`

public class Companies internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Users.IdPath.Get.Response.Company {
      val response = __client.get("companies")
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }
}
