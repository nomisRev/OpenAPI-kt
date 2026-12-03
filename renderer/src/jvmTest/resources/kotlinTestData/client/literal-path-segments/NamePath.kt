package io.github.nomisrev.render.test.client.literal.path.segments

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodedPath
import kotlin.String

public class NamePath internal constructor(
  private val __client: HttpClient,
  private val _name: String,
) {
  public val cancel: Cancel = Cancel(__client, _name)

  public class Cancel internal constructor(
    private val __client: HttpClient,
    private val _name: String,
  ) {
    public val post: Post = Post(__client, _name)

    public class Post internal constructor(
      private val __client: HttpClient,
      private val _name: String,
    ) {
      public suspend operator fun invoke() {
        val _operationPath = "${this._name.encodeURLParameter()}:cancel"
        val response = __client.post {
          this.url.encodedPath = _operationPath
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}
