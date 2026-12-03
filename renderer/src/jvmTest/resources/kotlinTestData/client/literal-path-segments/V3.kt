package io.github.nomisrev.render.test.client.literal.path.segments

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.http.encodedPath

public class V3 internal constructor(
  private val __client: HttpClient,
) {
  public val log: Log = Log(__client)

  public class Log internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val _operationPath = "v3:log"
        val response = __client.post {
          this.url.encodedPath = _operationPath
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}
