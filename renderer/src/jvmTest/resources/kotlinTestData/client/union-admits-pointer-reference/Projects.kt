package io.github.nomisrev.render.test.client.union.admits.pointer.reference

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class Projects internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("projects") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Response(
      public val title: String,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val owner: Owner? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val backup: Owner? = null,
    ) {
      @Serializable
      public data class Owner(
        public val name: String,
      )
    }
  }
}

internal fun admitsProjects_Get_Response(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["title"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["owner"]) { property -> admitsProjects_Get_Response_Owner(property, json, exact) }
  && admitsOptional(value["backup"]) { property -> admitsProjects_Get_Response_Owner(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "title", "owner", "backup" -> true; else -> false } }

internal fun admitsProjects_Get_Response_Owner(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "name" }
