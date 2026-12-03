package io.github.nomisrev.render.test.client.union.admits.pointer.reference

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class Orders internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(item: String? = null, recipient: Recipient? = null): Response {
      val response = __client.post("orders") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        contentType(ContentType.Application.Json)
        setBody(Body(item = item, recipient = recipient))
      }
      return when (response.status.value) {
        201 -> Response.Created(response.body())
        400 -> response.body<Response.BadRequest>()
        else -> throw ResponseException(response, "")
      }
    }

    @Serializable
    public data class Recipient(
      public val name: String,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    internal data class Body(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val item: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val recipient: Recipient? = null,
    )

    public sealed interface Response {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class CreatedBody(
        public val id: String,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val consignee: Consignee? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val validated: Consignee? = null,
      ) {
        @Serializable
        public data class Consignee(
          public val name: String,
        )
      }

      public data class Created(
        public val `value`: CreatedBody,
      ) : Response

      @Serializable
      public data class BadRequest(
        public val message: String,
      ) : Response
    }
  }
}

internal fun admitsOrders_Post_Recipient(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "name" }

internal fun admitsOrders_Post_Response_CreatedBody(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["consignee"]) { property -> admitsOrders_Post_Response_CreatedBody_Consignee(property, json, exact) }
  && admitsOptional(value["validated"]) { property -> admitsOrders_Post_Response_CreatedBody_Consignee(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "consignee", "validated" -> true; else -> false } }

internal fun admitsOrders_Post_Response_CreatedBody_Consignee(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "name" }
