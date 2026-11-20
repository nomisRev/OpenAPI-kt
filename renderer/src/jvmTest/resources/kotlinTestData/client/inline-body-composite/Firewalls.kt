package io.github.nomisrev.render.test.client.`inline`.body.composite

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

public class Firewalls internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      label: String,
      tags: List<String>? = null,
      devices: Devices? = null,
    ) {
      val response = __client.post("firewalls") {
        contentType(ContentType.Application.Json)
        setBody(Body(label = label, tags = tags, devices = devices))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Devices(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val linodes: List<Long>? = null,
    )

    /**
     * A firewall.
     */
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    internal data class Body(
      public val label: String,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val tags: List<String>? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val devices: Devices? = null,
    )
  }
}
