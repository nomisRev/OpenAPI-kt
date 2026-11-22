package io.github.nomisrev.render.test.client.nested.collection.response

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.`get`
import io.ktor.http.HttpStatusCode
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

public class Sealed internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("sealed")
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        else -> Response.Default(response.status)
      }
    }

    public sealed interface Response {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Item(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val a: String? = null,
      )

      public data class Ok(
        public val `value`: List<List<Item>>,
      ) : Response

      public data class Default(
        public val status: HttpStatusCode,
      ) : Response
    }
  }
}
