package io.github.nomisrev.render.test.client.expanded.path.parameter.types

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Shops internal constructor(
  private val __client: HttpClient,
) {
  public val retail: Retail = Retail(__client)

  public val wholesale: Wholesale = Wholesale(__client)

  public class Retail internal constructor(
    private val __client: HttpClient,
  ) {
    public val items: Items = Items(__client)

    public class Items internal constructor(
      private val __client: HttpClient,
    ) {
      public fun id(id: String): IdPath = IdPath(__client, id)

      public class IdPath internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public val put: Put = Put(__client, _id)

        public class Put internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend fun json(body: Kind.Items.IdPath.Put.Body): Kind.Items.IdPath.Put.Response {
            val response = __client.put("shops/retail/items/${checkedPathSegment(this._id.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              contentType(ContentType.Application.Json)
              setBody(body)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }

          public suspend fun xml(body: Kind.Items.IdPath.Put.Body): Kind.Items.IdPath.Put.Response {
            val response = __client.put("shops/retail/items/${checkedPathSegment(this._id.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              contentType(ContentType.Application.Xml)
              setBody(body)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }
      }
    }
  }

  public class Wholesale internal constructor(
    private val __client: HttpClient,
  ) {
    public val items: Items = Items(__client)

    public class Items internal constructor(
      private val __client: HttpClient,
    ) {
      public fun id(id: String): IdPath = IdPath(__client, id)

      public class IdPath internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public val put: Put = Put(__client, _id)

        public class Put internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend fun json(body: Kind.Items.IdPath.Put.Body): Kind.Items.IdPath.Put.Response {
            val response = __client.put("shops/wholesale/items/${checkedPathSegment(this._id.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              contentType(ContentType.Application.Json)
              setBody(body)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }

          public suspend fun xml(body: Kind.Items.IdPath.Put.Body): Kind.Items.IdPath.Put.Response {
            val response = __client.put("shops/wholesale/items/${checkedPathSegment(this._id.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              contentType(ContentType.Application.Xml)
              setBody(body)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }
      }
    }
  }

  public object Kind {
    public object Items {
      public object IdPath {
        public object Put {
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class Body(
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val name: String? = null,
          )

          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class Response(
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val state: State? = null,
          ) {
            @Serializable
            public enum class State(
              public val `value`: String,
            ) {
              @SerialName("new")
              New("new"),
              @SerialName("used")
              Used("used"),
              ;
            }
          }
        }
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
