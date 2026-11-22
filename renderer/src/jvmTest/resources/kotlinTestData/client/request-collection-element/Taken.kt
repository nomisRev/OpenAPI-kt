package io.github.nomisrev.render.test.client.request.collection.element

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Taken internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: List<Item2>, item: Item? = null) {
      val response = __client.post("taken") {
        if (item != null) {
          this.url.encodedParameters.append("item", item.value.encodeURLParameter())
        }
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    public enum class Item(
      public val `value`: String,
    ) {
      @SerialName("p")
      P("p"),
      @SerialName("q")
      Q("q"),
      ;
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Item2(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val a: String? = null,
    )
  }
}
