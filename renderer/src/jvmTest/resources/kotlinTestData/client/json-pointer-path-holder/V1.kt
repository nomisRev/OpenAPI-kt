package io.github.nomisrev.render.test.client.json.pointer.path.holder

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
import io.ktor.http.encodeURLParameter
import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class V1 internal constructor(
  private val __client: HttpClient,
) {
  public val payments: Payments = Payments(__client)

  public val bulk: Bulk = Bulk(__client)

  public class Payments internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun json(body: Service.Post.Body, sort: Service.Post.Sort? = null): Service.Post.Response {
        val response = __client.post("v1/payments") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (sort != null) {
            this.url.encodedParameters.append("sort", sort.value.encodeURLParameter())
          }
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        return when (response.status.value) {
          200 -> Service.Post.Response.Ok(response.body())
          404 -> Service.Post.Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public suspend fun xml(body: Service.Post.Body, sort: Service.Post.Sort? = null): Service.Post.Response {
        val response = __client.post("v1/payments") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (sort != null) {
            this.url.encodedParameters.append("sort", sort.value.encodeURLParameter())
          }
          contentType(ContentType.Application.Xml)
          setBody(body)
        }
        return when (response.status.value) {
          200 -> Service.Post.Response.Ok(response.body())
          404 -> Service.Post.Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }
    }
  }

  public class Bulk internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun json(body: Service.Post.Body, sort: Service.Post.Sort? = null): Service.Post.Response {
        val response = __client.post("v1/bulk") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (sort != null) {
            this.url.encodedParameters.append("sort", sort.value.encodeURLParameter())
          }
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        return when (response.status.value) {
          200 -> Service.Post.Response.Ok(response.body())
          404 -> Service.Post.Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public suspend fun xml(body: Service.Post.Body, sort: Service.Post.Sort? = null): Service.Post.Response {
        val response = __client.post("v1/bulk") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (sort != null) {
            this.url.encodedParameters.append("sort", sort.value.encodeURLParameter())
          }
          contentType(ContentType.Application.Xml)
          setBody(body)
        }
        return when (response.status.value) {
          200 -> Service.Post.Response.Ok(response.body())
          404 -> Service.Post.Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }
    }
  }

  public object Service {
    public object Post {
      @Serializable
      public enum class Sort(
        public val `value`: String,
      ) {
        @SerialName("name")
        Name("name"),
        @SerialName("age")
        Age("age"),
        ;
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Body(
        public val item: String,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val recipient: Recipient? = null,
      ) {
        @Serializable
        public data class Recipient(
          public val name: String,
        )
      }

      public sealed interface Response {
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class OkBody(
          public val id: String,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val owner: Owner? = null,
        ) {
          @Serializable
          public data class Owner(
            public val name: String,
          )
        }

        public data class Ok(
          public val `value`: OkBody,
        ) : Response

        @Serializable
        public data class NotFoundBody(
          public val message: String,
        )

        public data class NotFound(
          public val `value`: NotFoundBody,
        ) : Response
      }
    }
  }
}

internal fun admitsV1_Service_Post_Sort(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, V1.Service.Post.Sort.serializer().descriptor)

internal fun admitsV1_Service_Post_Body(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["item"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["recipient"]) { property -> admitsV1_Service_Post_Body_Recipient(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "item", "recipient" -> true; else -> false } }

internal fun admitsV1_Service_Post_Body_Recipient(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "name" }

internal fun admitsV1_Service_Post_Response_OkBody(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["owner"]) { property -> admitsV1_Service_Post_Response_OkBody_Owner(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "owner" -> true; else -> false } }

internal fun admitsV1_Service_Post_Response_OkBody_Owner(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "name" }
