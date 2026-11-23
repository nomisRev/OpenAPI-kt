package io.github.nomisrev.render.test.client.json.pointer.copied.schema

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.delete

public class Vendors internal constructor(
  private val __client: HttpClient,
) {
  public val tesla: TESLA = TESLA(__client)

  public val bmw: BMW = BMW(__client)

  public class TESLA internal constructor(
    private val __client: HttpClient,
  ) {
    public val delete: Delete = Delete(__client)

    public class Delete internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val response = __client.delete("vendors/TESLA")
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class BMW internal constructor(
    private val __client: HttpClient,
  ) {
    public val delete: Delete = Delete(__client)

    public class Delete internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val response = __client.delete("vendors/BMW")
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}
