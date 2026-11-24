package io.github.nomisrev.render.test.client.flattened.body.type.name

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.delete
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Tagged internal constructor(
  private val __client: HttpClient,
) {
  public val delete: Delete = Delete(__client)

  public val put: Put = Put(__client)

  @Serializable
  public enum class Tagging(
    public val `value`: String,
  ) {
    @SerialName("true")
    True("true"),
    ;
  }

  public class Delete internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(tagging: Tagging) {
      val response = __client.delete("tagged") {
        this.url.encodedParameters.append("tagging", tagging.value.encodeURLParameter())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }

  public class Put internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(tagging: Tagging, bodyTagging: BodyTagging) {
      val response = __client.put("tagged") {
        this.url.encodedParameters.append("tagging", tagging.value.encodeURLParameter())
        contentType(ContentType.Application.Json)
        setBody(Body(tagging = bodyTagging))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class BodyTagging(
      @SerialName("Key")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val key: String? = null,
    )

    @Serializable
    internal data class Body(
      @SerialName("Tagging")
      public val tagging: BodyTagging,
    )
  }
}
