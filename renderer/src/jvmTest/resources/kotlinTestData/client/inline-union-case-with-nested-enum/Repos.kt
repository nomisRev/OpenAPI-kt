package io.github.nomisrev.render.test.client.`inline`.union.case.with.nested.`enum`

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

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
      public val pages: Pages = Pages(__client, _owner, _repo)

      public class Pages internal constructor(
        private val __client: HttpClient,
        private val _owner: String,
        private val _repo: String,
      ) {
        public val put: Put = Put(__client, _owner, _repo)

        public class Put internal constructor(
          private val __client: HttpClient,
          private val _owner: String,
          private val _repo: String,
        ) {
          public suspend operator fun invoke(source: Source? = null) {
            val response = __client.put("repos/${checkedPathSegment(this._owner.encodeURLParameter())}/${checkedPathSegment(this._repo.encodeURLParameter())}/pages") {
              contentType(ContentType.Application.Json)
              setBody(Body(source = source))
            }
            if (response.status.value != 204) throw ResponseException(response, "")
          }

          @Serializable(with = Source.Serializer::class)
          public sealed interface Source {
            @Serializable
            public enum class GhPagesOrMasterOrMasterDocs(
              public val `value`: String,
            ) : Source {
              @SerialName("gh-pages")
              GhPages("gh-pages"),
              @SerialName("master")
              Master("master"),
              @SerialName("master /docs")
              MasterDocs("master /docs"),
              ;
            }

            @Serializable
            public data class BranchAndPath(
              public val branch: String,
              public val path: Path,
            ) : Source {
              @Serializable
              public enum class Path(
                public val `value`: String,
              ) {
                @SerialName("/")
                Slash("/"),
                @SerialName("/docs")
                Docs("/docs"),
                ;
              }
            }

            public object Serializer : KSerializer<Source> {
              @OptIn(
                InternalSerializationApi::class,
                ExperimentalSerializationApi::class,
              )
              override val descriptor: SerialDescriptor =
                  buildSerialDescriptor("io.github.nomisrev.render.test.client.inline.union.case.with.nested.enum.Repos.OwnerPath.RepoPath.Pages.Put.Source", PolymorphicKind.SEALED) {
                element("GhPagesOrMasterOrMasterDocs", GhPagesOrMasterOrMasterDocs.serializer().descriptor)
                element("BranchAndPath", BranchAndPath.serializer().descriptor)
              }

              override fun deserialize(decoder: Decoder): Source {
                val value = decoder.decodeSerializableValue(JsonElement.serializer())
                val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
                return when {
                  value is JsonPrimitive && value.isString -> json.decodeCase("Repos.OwnerPath.RepoPath.Pages.Put.Source", "GhPagesOrMasterOrMasterDocs", GhPagesOrMasterOrMasterDocs.serializer(), value)
                  value is JsonObject -> json.decodeCase("Repos.OwnerPath.RepoPath.Pages.Put.Source", "BranchAndPath", BranchAndPath.serializer(), value)
                  else -> throw UnionSerializationException(value, "expected a string or an object")
                }
              }

              override fun serialize(encoder: Encoder, `value`: Source) {
                when(value) {
                  is GhPagesOrMasterOrMasterDocs -> encoder.encodeSerializableValue(GhPagesOrMasterOrMasterDocs.serializer(), value)
                  is BranchAndPath -> encoder.encodeSerializableValue(BranchAndPath.serializer(), value)
                }
              }
            }
          }

          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          internal data class Body(
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val source: Source? = null,
          )
        }
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
