package io.github.nomisrev.render.test.client.flattened.body.type.name

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Pair internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke() {
      val response = __client.post("pair")
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend operator fun invoke(fooBar: FooBar? = null, foo_bar: Foo_bar? = null) {
      val response = __client.post("pair") {
        contentType(ContentType.Application.Json)
        setBody(Body(fooBar = fooBar, foo_bar = foo_bar))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class FooBar(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val a: String? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Foo_bar(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val b: Long? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    internal data class Body(
      @SerialName("foo-bar")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val fooBar: FooBar? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val foo_bar: Foo_bar? = null,
    )
  }
}
