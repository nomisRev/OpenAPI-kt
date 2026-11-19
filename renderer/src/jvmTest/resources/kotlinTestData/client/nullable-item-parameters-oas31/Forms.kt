package io.github.nomisrev.render.test.client.nullable.item.parameters.oas31

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
import kotlin.Long
import kotlin.String
import kotlin.collections.List

public class Forms internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      tags: List<String?>? = null,
      counts: List<Count?>? = null,
      statuses: List<Status?>? = null,
      joined: List<Long?>? = null,
    ) {
      val response = __client.post("forms") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          if (tags != null) {
            appendAll("tags", tags.filterNotNull())
          }
          if (counts != null) {
            appendAll("counts", counts.filterNotNull().map { it.value.toString() })
          }
          if (statuses != null) {
            appendAll("statuses", statuses.filterNotNull().map { it.value })
          }
          if (joined.orEmpty().filterNotNull().isNotEmpty()) {
            append("joined", joined.orEmpty().filterNotNull().joinToString(","))
          }
        }.formUrlEncode())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
