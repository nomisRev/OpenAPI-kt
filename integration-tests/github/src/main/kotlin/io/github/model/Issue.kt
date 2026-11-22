package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlin.time.Instant
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Issues are a great way to keep track of tasks, enhancements, and bugs for your projects.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Issue(
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  public val url: String,
  @SerialName("repository_url")
  public val repositoryUrl: String,
  @SerialName("labels_url")
  public val labelsUrl: String,
  @SerialName("comments_url")
  public val commentsUrl: String,
  @SerialName("events_url")
  public val eventsUrl: String,
  @SerialName("html_url")
  public val htmlUrl: String,
  public val number: Long,
  public val state: String,
  @SerialName("state_reason")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val stateReason: Optional<StateReason> = Optional.Absent,
  public val title: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val body: Optional<String> = Optional.Absent,
  public val user: NullableSimpleUser?,
  public val labels: List<Labels>,
  public val assignee: NullableSimpleUser?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val assignees: List<SimpleUser>? = null,
  public val milestone: NullableMilestone?,
  public val locked: Boolean,
  @SerialName("active_lock_reason")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val activeLockReason: Optional<String> = Optional.Absent,
  public val comments: Long,
  @SerialName("pull_request")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val pullRequest: PullRequest? = null,
  @SerialName("closed_at")
  public val closedAt: Instant?,
  @SerialName("created_at")
  public val createdAt: Instant,
  @SerialName("updated_at")
  public val updatedAt: Instant,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val draft: Boolean? = null,
  @SerialName("closed_by")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val closedBy: Optional<NullableSimpleUser> = Optional.Absent,
  @SerialName("body_html")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val bodyHtml: String? = null,
  @SerialName("body_text")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val bodyText: String? = null,
  @SerialName("timeline_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val timelineUrl: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val type: Optional<IssueType> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val repository: Repository? = null,
  @SerialName("performed_via_github_app")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val performedViaGithubApp: Optional<NullableIntegration> = Optional.Absent,
  @SerialName("author_association")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val authorAssociation: AuthorAssociation? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val reactions: ReactionRollup? = null,
  @SerialName("sub_issues_summary")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val subIssuesSummary: SubIssuesSummary? = null,
  @SerialName("parent_issue_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val parentIssueUrl: Optional<String> = Optional.Absent,
  @SerialName("pinned_comment")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val pinnedComment: Optional<NullableIssueComment> = Optional.Absent,
  @SerialName("issue_dependencies_summary")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val issueDependenciesSummary: IssueDependenciesSummary? = null,
  @SerialName("issue_field_values")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val issueFieldValues: List<IssueFieldValue>? = null,
) {
  @Serializable(with = Labels.Serializer::class)
  public sealed interface Labels {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : Labels

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class IdAndNodeIdAndUrlAndNameAndDescriptionAndColorAndDefault(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val id: Long? = null,
      @SerialName("node_id")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val nodeId: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val url: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val name: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val description: Optional<String> = Optional.Absent,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val color: Optional<String> = Optional.Absent,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val default: Boolean? = null,
    ) : Labels

    public object Serializer : KSerializer<Labels> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.model.Issue.Labels", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("IdAndNodeIdAndUrlAndNameAndDescriptionAndColorAndDefault", IdAndNodeIdAndUrlAndNameAndDescriptionAndColorAndDefault.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Labels {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Issue.Labels", "CaseString", String.serializer(), value))
          value is JsonObject -> json.decodeCase("Issue.Labels", "IdAndNodeIdAndUrlAndNameAndDescriptionAndColorAndDefault", IdAndNodeIdAndUrlAndNameAndDescriptionAndColorAndDefault.serializer(), value)
          else -> throw UnionSerializationException(value, "expected a string or an object")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Labels) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is IdAndNodeIdAndUrlAndNameAndDescriptionAndColorAndDefault -> encoder.encodeSerializableValue(IdAndNodeIdAndUrlAndNameAndDescriptionAndColorAndDefault.serializer(), value)
        }
      }
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class PullRequest(
    @SerialName("merged_at")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val mergedAt: Optional<Instant> = Optional.Absent,
    @SerialName("diff_url")
    public val diffUrl: String?,
    @SerialName("html_url")
    public val htmlUrl: String?,
    @SerialName("patch_url")
    public val patchUrl: String?,
    public val url: String?,
  )

  @Serializable
  public enum class StateReason(
    public val `value`: String,
  ) {
    @SerialName("completed")
    Completed("completed"),
    @SerialName("reopened")
    Reopened("reopened"),
    @SerialName("not_planned")
    NotPlanned("not_planned"),
    @SerialName("duplicate")
    Duplicate("duplicate"),
    ;
  }
}

internal fun admitsIssue(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["repository_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["labels_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["comments_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["events_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["number"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["state"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["state_reason"], json, exact) { property -> admitsIssue_StateReason(property, json, exact) }
  && admitsRequired(value["title"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["body"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["user"], json, exact) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsRequired(value["labels"]) { property -> (property as? JsonArray)?.all { item -> admitsIssue_Labels(item, json, exact) } == true }
  && admitsNullable(value["assignee"], json, exact) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsOptional(value["assignees"]) { property -> (property as? JsonArray)?.all { item -> admitsSimpleUser(item, json, exact) } == true }
  && admitsNullable(value["milestone"], json, exact) { property -> admitsNullableMilestone(property, json, exact) }
  && admitsRequired(value["locked"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["active_lock_reason"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["comments"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["pull_request"]) { property -> admitsIssue_PullRequest(property, json, exact) }
  && admitsNullable(value["closed_at"], json, exact) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsOptional(value["draft"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["closed_by"]) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsOptional(value["body_html"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["body_text"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["timeline_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["type"]) { property -> admitsIssueType(property, json, exact) }
  && admitsOptional(value["repository"]) { property -> admitsRepository(property, json, exact) }
  && admitsOptional(value["performed_via_github_app"]) { property -> admitsNullableIntegration(property, json, exact) }
  && admitsOptionalEnum(value["author_association"], json, exact) { property -> admitsAuthorAssociation(property, json, exact) }
  && admitsOptional(value["reactions"]) { property -> admitsReactionRollup(property, json, exact) }
  && admitsOptional(value["sub_issues_summary"]) { property -> admitsSubIssuesSummary(property, json, exact) }
  && admitsOptional(value["parent_issue_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["pinned_comment"]) { property -> admitsNullableIssueComment(property, json, exact) }
  && admitsOptional(value["issue_dependencies_summary"]) { property -> admitsIssueDependenciesSummary(property, json, exact) }
  && admitsOptional(value["issue_field_values"]) { property -> (property as? JsonArray)?.all { item -> admitsIssueFieldValue(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "url", "repository_url", "labels_url", "comments_url", "events_url", "html_url", "number", "state", "state_reason", "title", "body", "user", "labels", "assignee", "assignees", "milestone", "locked", "active_lock_reason", "comments", "pull_request", "closed_at", "created_at", "updated_at", "draft", "closed_by", "body_html", "body_text", "timeline_url", "type", "repository", "performed_via_github_app", "author_association", "reactions", "sub_issues_summary", "parent_issue_url", "pinned_comment", "issue_dependencies_summary", "issue_field_values" -> true; else -> false } }

internal fun admitsIssue_Labels(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonObject -> admitsIssue_Labels_IdAndNodeIdAndUrlAndNameAndDescriptionAndColorAndDefault(value, json, exact)
  else -> false
}

internal fun admitsIssue_Labels_IdAndNodeIdAndUrlAndNameAndDescriptionAndColorAndDefault(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["id"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["color"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["default"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "url", "name", "description", "color", "default" -> true; else -> false } }

internal fun admitsIssue_PullRequest(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["merged_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsNullable(value["diff_url"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["html_url"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["patch_url"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["url"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "merged_at", "diff_url", "html_url", "patch_url", "url" -> true; else -> false } }

internal fun admitsIssue_StateReason(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Issue.StateReason.serializer().descriptor)
