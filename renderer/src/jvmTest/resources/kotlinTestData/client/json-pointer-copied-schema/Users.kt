package io.github.nomisrev.render.test.client.json.pointer.copied.schema

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.Boolean
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

public class Users internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(sort: Sort? = null, fields: List<Fields>? = null) {
      val response = __client.get("users") {
        if (sort != null) {
          this.url.encodedParameters.append("sort", sort.value.encodeURLParameter())
        }
        fields?.forEach { this.url.encodedParameters.append("fields", it.value.encodeURLParameter()) }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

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

    @Serializable
    public enum class Fields(
      public val `value`: String,
    ) {
      @SerialName("id")
      Id("id"),
      @SerialName("name")
      Name("name"),
      ;
    }
  }
}

internal fun admitsUsers_Get_Sort(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Users.Get.Sort.serializer().descriptor)
