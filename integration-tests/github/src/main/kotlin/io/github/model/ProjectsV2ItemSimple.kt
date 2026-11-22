package io.github.model

import kotlin.Boolean
import kotlin.Double
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlin.time.Instant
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

/**
 * An item belonging to a project
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class ProjectsV2ItemSimple(
  public val id: Double,
  @SerialName("node_id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val nodeId: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val content: Content? = null,
  @SerialName("content_type")
  public val contentType: ProjectsV2ItemContentType,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val creator: SimpleUser? = null,
  @SerialName("created_at")
  public val createdAt: Instant,
  @SerialName("updated_at")
  public val updatedAt: Instant,
  @SerialName("archived_at")
  public val archivedAt: Instant?,
  @SerialName("project_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val projectUrl: String? = null,
  @SerialName("item_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val itemUrl: String? = null,
) {
  /**
   * The content represented by the item.
   */
  @Serializable(with = Content.Serializer::class)
  public sealed interface Content {
    @Serializable
    @JvmInline
    public value class CaseIssue(
      public val `value`: Issue,
    ) : Content

    @Serializable
    @JvmInline
    public value class CasePullRequestSimple(
      public val `value`: PullRequestSimple,
    ) : Content

    @Serializable
    @JvmInline
    public value class CaseProjectsV2DraftIssue(
      public val `value`: ProjectsV2DraftIssue,
    ) : Content

    public object Serializer : KSerializer<Content> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.model.ProjectsV2ItemSimple.Content", PolymorphicKind.SEALED) {
        element("CaseIssue", Issue.serializer().descriptor)
        element("CasePullRequestSimple", PullRequestSimple.serializer().descriptor)
        element("CaseProjectsV2DraftIssue", ProjectsV2DraftIssue.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Content {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        fun admitted(exact: Boolean): Content? = when {
          admitsIssue(value, json, exact) -> CaseIssue(json.decodeCase("ProjectsV2ItemSimple.Content", "CaseIssue", Issue.serializer(), value))
          admitsPullRequestSimple(value, json, exact) -> CasePullRequestSimple(json.decodeCase("ProjectsV2ItemSimple.Content", "CasePullRequestSimple", PullRequestSimple.serializer(), value))
          admitsProjectsV2DraftIssue(value, json, exact) -> CaseProjectsV2DraftIssue(json.decodeCase("ProjectsV2ItemSimple.Content", "CaseProjectsV2DraftIssue", ProjectsV2DraftIssue.serializer(), value))
          else -> null
        }
        return when {
          value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
          "url" in value -> when {
            "repository_url" in value -> when {
              admitsIssue(value, json, true) -> CaseIssue(json.decodeCase("ProjectsV2ItemSimple.Content", "CaseIssue", Issue.serializer(), value))
              else -> admitted(true) ?: when {
                admitsIssue(value, json, false) -> CaseIssue(json.decodeCase("ProjectsV2ItemSimple.Content", "CaseIssue", Issue.serializer(), value))
                else -> admitted(false) ?: CaseIssue(json.decodeCase("ProjectsV2ItemSimple.Content", "CaseIssue", Issue.serializer(), value))
              }
            }
            "diff_url" in value -> when {
              admitsPullRequestSimple(value, json, true) -> CasePullRequestSimple(json.decodeCase("ProjectsV2ItemSimple.Content", "CasePullRequestSimple", PullRequestSimple.serializer(), value))
              else -> admitted(true) ?: when {
                admitsPullRequestSimple(value, json, false) -> CasePullRequestSimple(json.decodeCase("ProjectsV2ItemSimple.Content", "CasePullRequestSimple", PullRequestSimple.serializer(), value))
                else -> admitted(false) ?: CasePullRequestSimple(json.decodeCase("ProjectsV2ItemSimple.Content", "CasePullRequestSimple", PullRequestSimple.serializer(), value))
              }
            }
            else -> throw UnionSerializationException(value, "expected one of the keys [repository_url, diff_url]")
          }
          else -> when {
            admitsProjectsV2DraftIssue(value, json, true) -> CaseProjectsV2DraftIssue(json.decodeCase("ProjectsV2ItemSimple.Content", "CaseProjectsV2DraftIssue", ProjectsV2DraftIssue.serializer(), value))
            else -> admitted(true) ?: when {
              admitsProjectsV2DraftIssue(value, json, false) -> CaseProjectsV2DraftIssue(json.decodeCase("ProjectsV2ItemSimple.Content", "CaseProjectsV2DraftIssue", ProjectsV2DraftIssue.serializer(), value))
              else -> admitted(false) ?: CaseProjectsV2DraftIssue(json.decodeCase("ProjectsV2ItemSimple.Content", "CaseProjectsV2DraftIssue", ProjectsV2DraftIssue.serializer(), value))
            }
          }
        }
      }

      override fun serialize(encoder: Encoder, `value`: Content) {
        when(value) {
          is CaseIssue -> encoder.encodeSerializableValue(Issue.serializer(), value.value)
          is CasePullRequestSimple -> encoder.encodeSerializableValue(PullRequestSimple.serializer(), value.value)
          is CaseProjectsV2DraftIssue -> encoder.encodeSerializableValue(ProjectsV2DraftIssue.serializer(), value.value)
        }
      }
    }
  }
}
