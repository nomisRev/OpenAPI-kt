package io.github.nomisrev.render.test.client.`inline`.anyof.response.nested.path

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLParameter
import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class Repos internal constructor(
  private val __client: HttpClient,
) {
  public fun owner(owner: String): OwnerPath = OwnerPath(__client, owner)

  public class OwnerPath internal constructor(
    private val __client: HttpClient,
    private val _owner: String,
  ) {
    public fun repo(repo: String): RepoPath = RepoPath(__client, _owner, repo)

    public class RepoPath internal constructor(
      private val __client: HttpClient,
      private val _owner: String,
      private val _repo: String,
    ) {
      public val interactionLimits: InteractionLimits = InteractionLimits(__client, _owner, _repo)

      public class InteractionLimits internal constructor(
        private val __client: HttpClient,
        private val _owner: String,
        private val _repo: String,
      ) {
        public val `get`: Get = Get(__client, _owner, _repo)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _owner: String,
          private val _repo: String,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.get("repos/${checkedPathSegment(this._owner.encodeURLParameter())}/${checkedPathSegment(this._repo.encodeURLParameter())}/interaction-limits") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }

          @Serializable(with = Response.Serializer::class)
          public sealed interface Response {
            @Serializable
            public data class LimitAndOrigin(
              public val limit: String,
              public val origin: String,
            ) : Response

            @Serializable
            public data object Empty : Response

            public object Serializer : KSerializer<Response> {
              @OptIn(
                InternalSerializationApi::class,
                ExperimentalSerializationApi::class,
              )
              override val descriptor: SerialDescriptor =
                  buildSerialDescriptor("io.github.nomisrev.render.test.client.inline.anyof.response.nested.path.Repos.OwnerPath.RepoPath.InteractionLimits.Get.Response", PolymorphicKind.SEALED) {
                element("LimitAndOrigin", LimitAndOrigin.serializer().descriptor)
                element("Empty", Empty.serializer().descriptor)
              }

              override fun deserialize(decoder: Decoder): Response {
                val value = decoder.decodeSerializableValue(JsonElement.serializer())
                val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
                return when {
                  value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
                  "limit" in value -> when {
                    admitsRepos_OwnerPath_RepoPath_InteractionLimits_Get_Response_LimitAndOrigin(value, json, true) -> json.decodeCase("Repos.OwnerPath.RepoPath.InteractionLimits.Get.Response", "LimitAndOrigin", LimitAndOrigin.serializer(), value)
                    admitsUnit(value, json) -> json.decodeCase("Repos.OwnerPath.RepoPath.InteractionLimits.Get.Response", "Empty", Empty.serializer(), value)
                    admitsRepos_OwnerPath_RepoPath_InteractionLimits_Get_Response_LimitAndOrigin(value, json, false) -> json.decodeCase("Repos.OwnerPath.RepoPath.InteractionLimits.Get.Response", "LimitAndOrigin", LimitAndOrigin.serializer(), value)
                    admitsUnit(value, json) -> json.decodeCase("Repos.OwnerPath.RepoPath.InteractionLimits.Get.Response", "Empty", Empty.serializer(), value)
                    else -> json.decodeCase("Repos.OwnerPath.RepoPath.InteractionLimits.Get.Response", "LimitAndOrigin", LimitAndOrigin.serializer(), value)
                  }
                  else -> when {
                    admitsUnit(value, json) -> json.decodeCase("Repos.OwnerPath.RepoPath.InteractionLimits.Get.Response", "Empty", Empty.serializer(), value)
                    admitsRepos_OwnerPath_RepoPath_InteractionLimits_Get_Response_LimitAndOrigin(value, json, true) -> json.decodeCase("Repos.OwnerPath.RepoPath.InteractionLimits.Get.Response", "LimitAndOrigin", LimitAndOrigin.serializer(), value)
                    admitsUnit(value, json) -> json.decodeCase("Repos.OwnerPath.RepoPath.InteractionLimits.Get.Response", "Empty", Empty.serializer(), value)
                    admitsRepos_OwnerPath_RepoPath_InteractionLimits_Get_Response_LimitAndOrigin(value, json, false) -> json.decodeCase("Repos.OwnerPath.RepoPath.InteractionLimits.Get.Response", "LimitAndOrigin", LimitAndOrigin.serializer(), value)
                    else -> json.decodeCase("Repos.OwnerPath.RepoPath.InteractionLimits.Get.Response", "Empty", Empty.serializer(), value)
                  }
                }
              }

              override fun serialize(encoder: Encoder, `value`: Response) {
                when(value) {
                  is LimitAndOrigin -> encoder.encodeSerializableValue(LimitAndOrigin.serializer(), value)
                  is Empty -> encoder.encodeSerializableValue(Empty.serializer(), value)
                }
              }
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

internal fun admitsRepos_OwnerPath_RepoPath_InteractionLimits_Get_Response_LimitAndOrigin(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["limit"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["origin"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "limit", "origin" -> true; else -> false } }
