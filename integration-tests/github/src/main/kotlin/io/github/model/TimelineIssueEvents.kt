package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.Set
import kotlin.jvm.JvmInline
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Timeline Event
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class TimelineIssueEvents(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val id: Long? = null,
  @SerialName("node_id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val nodeId: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val url: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val actor: SimpleUser? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val event: String? = null,
  @SerialName("commit_id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val commitId: Optional<String> = Optional.Absent,
  @SerialName("commit_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val commitUrl: Optional<String> = Optional.Absent,
  @SerialName("created_at")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val createdAt: CreatedAt? = null,
  @SerialName("performed_via_github_app")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val performedViaGithubApp: Optional<PerformedViaGithubApp> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val label: Label? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val milestone: Milestone? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val rename: Rename? = null,
  @SerialName("review_requester")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val reviewRequester: SimpleUser? = null,
  @SerialName("requested_team")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val requestedTeam: Team? = null,
  @SerialName("requested_reviewer")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val requestedReviewer: SimpleUser? = null,
  @SerialName("dismissed_review")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val dismissedReview: DismissedReview? = null,
  @SerialName("lock_reason")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val lockReason: Optional<String> = Optional.Absent,
  @SerialName("project_card")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val projectCard: ProjectCard? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val body: Optional<String> = Optional.Absent,
  @SerialName("body_text")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val bodyText: String? = null,
  @SerialName("body_html")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val bodyHtml: String? = null,
  @SerialName("html_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val htmlUrl: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val user: SimpleUser? = null,
  @SerialName("updated_at")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val updatedAt: Optional<Instant> = Optional.Absent,
  @SerialName("issue_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val issueUrl: String? = null,
  @SerialName("author_association")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val authorAssociation: AuthorAssociation? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val reactions: ReactionRollup? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val pin: Optional<NullablePinnedIssueComment> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val source: Source? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val sha: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val author: Author? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val committer: Committer? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val message: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val tree: Tree? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val parents: List<Parents>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val verification: Verification? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val state: String? = null,
  @SerialName("pull_request_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val pullRequestUrl: String? = null,
  @SerialName("_links")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val links: Links? = null,
  @SerialName("submitted_at")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val submittedAt: Instant? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val comments: Comments? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val assignee: SimpleUser? = null,
  @SerialName("state_reason")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val stateReason: Optional<String> = Optional.Absent,
) {
  /**
   * Identifying information for the git-user
   */
  @Serializable
  public data class Author(
    public val date: Instant,
    public val email: String,
    public val name: String,
  )

  @Serializable(with = Comments.Serializer::class)
  public sealed interface Comments {
    @Serializable
    @JvmInline
    public value class CasePullRequestReviewCommentList(
      public val `value`: List<PullRequestReviewComment>,
    ) : Comments

    @Serializable
    @JvmInline
    public value class CaseCommitCommentList(
      public val `value`: List<CommitComment>,
    ) : Comments

    public object Serializer : KSerializer<Comments> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.model.TimelineIssueEvents.Comments", PolymorphicKind.SEALED) {
        element("CasePullRequestReviewCommentList", ListSerializer(PullRequestReviewComment.serializer()).descriptor)
        element("CaseCommitCommentList", ListSerializer(CommitComment.serializer()).descriptor)
      }

      override fun deserialize(decoder: Decoder): Comments {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        if (!(value is JsonArray)) throw UnionSerializationException(value, "expected an array")
        return when (val first = value.firstOrNull()) {
          null -> CasePullRequestReviewCommentList(json.decodeCase("TimelineIssueEvents.Comments", "CasePullRequestReviewCommentList", ListSerializer(PullRequestReviewComment.serializer()), value))
          else -> when {
            first !is JsonObject -> throw UnionSerializationException(value, "expected the first element to be an object")
            "pull_request_review_id" in first -> when {
              (value as? JsonArray)?.all { item -> admitsPullRequestReviewComment(item, json, true) } == true -> CasePullRequestReviewCommentList(json.decodeCase("TimelineIssueEvents.Comments", "CasePullRequestReviewCommentList", ListSerializer(PullRequestReviewComment.serializer()), value))
              (value as? JsonArray)?.all { item -> admitsCommitComment(item, json, true) } == true -> CaseCommitCommentList(json.decodeCase("TimelineIssueEvents.Comments", "CaseCommitCommentList", ListSerializer(CommitComment.serializer()), value))
              (value as? JsonArray)?.all { item -> admitsPullRequestReviewComment(item, json, false) } == true -> CasePullRequestReviewCommentList(json.decodeCase("TimelineIssueEvents.Comments", "CasePullRequestReviewCommentList", ListSerializer(PullRequestReviewComment.serializer()), value))
              (value as? JsonArray)?.all { item -> admitsCommitComment(item, json, false) } == true -> CaseCommitCommentList(json.decodeCase("TimelineIssueEvents.Comments", "CaseCommitCommentList", ListSerializer(CommitComment.serializer()), value))
              else -> CasePullRequestReviewCommentList(json.decodeCase("TimelineIssueEvents.Comments", "CasePullRequestReviewCommentList", ListSerializer(PullRequestReviewComment.serializer()), value))
            }
            else -> when {
              (value as? JsonArray)?.all { item -> admitsCommitComment(item, json, true) } == true -> CaseCommitCommentList(json.decodeCase("TimelineIssueEvents.Comments", "CaseCommitCommentList", ListSerializer(CommitComment.serializer()), value))
              (value as? JsonArray)?.all { item -> admitsPullRequestReviewComment(item, json, true) } == true -> CasePullRequestReviewCommentList(json.decodeCase("TimelineIssueEvents.Comments", "CasePullRequestReviewCommentList", ListSerializer(PullRequestReviewComment.serializer()), value))
              (value as? JsonArray)?.all { item -> admitsCommitComment(item, json, false) } == true -> CaseCommitCommentList(json.decodeCase("TimelineIssueEvents.Comments", "CaseCommitCommentList", ListSerializer(CommitComment.serializer()), value))
              (value as? JsonArray)?.all { item -> admitsPullRequestReviewComment(item, json, false) } == true -> CasePullRequestReviewCommentList(json.decodeCase("TimelineIssueEvents.Comments", "CasePullRequestReviewCommentList", ListSerializer(PullRequestReviewComment.serializer()), value))
              else -> CaseCommitCommentList(json.decodeCase("TimelineIssueEvents.Comments", "CaseCommitCommentList", ListSerializer(CommitComment.serializer()), value))
            }
          }
        }
      }

      override fun serialize(encoder: Encoder, `value`: Comments) {
        when(value) {
          is CasePullRequestReviewCommentList -> encoder.encodeSerializableValue(ListSerializer(PullRequestReviewComment.serializer()), value.value)
          is CaseCommitCommentList -> encoder.encodeSerializableValue(ListSerializer(CommitComment.serializer()), value.value)
        }
      }
    }
  }

  /**
   * Identifying information for the git-user
   */
  @Serializable
  public data class Committer(
    public val date: Instant,
    public val email: String,
    public val name: String,
  )

  @Serializable(with = CreatedAt.Serializer::class)
  @OptIn(ExperimentalTime::class)
  public sealed interface CreatedAt {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : CreatedAt

    @Serializable
    @JvmInline
    public value class CaseDateTime(
      public val `value`: Instant,
    ) : CreatedAt

    public object Serializer : KSerializer<CreatedAt> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.model.TimelineIssueEvents.CreatedAt", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseDateTime", Instant.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): CreatedAt {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
        return when {
          admitsInstant(value, json, false) -> CaseDateTime(json.decodeCase("TimelineIssueEvents.CreatedAt", "CaseDateTime", Instant.serializer(), value))
          else -> CaseString(json.decodeCase("TimelineIssueEvents.CreatedAt", "CaseString", String.serializer(), value))
        }
      }

      override fun serialize(encoder: Encoder, `value`: CreatedAt) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseDateTime -> encoder.encodeSerializableValue(Instant.serializer(), value.value)
        }
      }
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class DismissedReview(
    public val state: String,
    @SerialName("review_id")
    public val reviewId: Long,
    @SerialName("dismissal_message")
    public val dismissalMessage: String?,
    @SerialName("dismissal_commit_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val dismissalCommitId: String? = null,
  )

  @Serializable
  public data class Label(
    public val name: String,
    public val color: String,
  )

  @Serializable
  public data class Links(
    public val html: Html,
    @SerialName("pull_request")
    public val pullRequest: PullRequest,
  ) {
    @Serializable
    public data class Html(
      public val href: String,
    )

    @Serializable
    public data class PullRequest(
      public val href: String,
    )
  }

  @Serializable
  public data class Milestone(
    public val title: String,
  )

  @Serializable
  public data class Parents(
    public val sha: String,
    public val url: String,
    @SerialName("html_url")
    public val htmlUrl: String,
  )

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class PerformedViaGithubApp(
    public val id: Long,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val slug: String? = null,
    @SerialName("node_id")
    public val nodeId: String,
    @SerialName("client_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val clientId: String? = null,
    public val owner: Owner,
    public val name: String,
    public val description: String?,
    @SerialName("external_url")
    public val externalUrl: String,
    @SerialName("html_url")
    public val htmlUrl: String,
    @SerialName("created_at")
    public val createdAt: Instant,
    @SerialName("updated_at")
    public val updatedAt: Instant,
    public val permissions: Permissions,
    public val events: List<String>,
    @SerialName("installations_count")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val installationsCount: Long? = null,
  ) {
    @Serializable(with = Owner.Serializer::class)
    public sealed interface Owner {
      @Serializable
      @JvmInline
      public value class CaseSimpleUser(
        public val `value`: SimpleUser,
      ) : Owner

      @Serializable
      @JvmInline
      public value class CaseEnterprise(
        public val `value`: Enterprise,
      ) : Owner

      public object Serializer : KSerializer<Owner> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.github.model.TimelineIssueEvents.PerformedViaGithubApp.Owner", PolymorphicKind.SEALED) {
          element("CaseSimpleUser", SimpleUser.serializer().descriptor)
          element("CaseEnterprise", Enterprise.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): Owner {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
            "login" in value -> when {
              admitsSimpleUser(value, json, true) -> CaseSimpleUser(json.decodeCase("TimelineIssueEvents.PerformedViaGithubApp.Owner", "CaseSimpleUser", SimpleUser.serializer(), value))
              admitsEnterprise(value, json, true) -> CaseEnterprise(json.decodeCase("TimelineIssueEvents.PerformedViaGithubApp.Owner", "CaseEnterprise", Enterprise.serializer(), value))
              admitsSimpleUser(value, json, false) -> CaseSimpleUser(json.decodeCase("TimelineIssueEvents.PerformedViaGithubApp.Owner", "CaseSimpleUser", SimpleUser.serializer(), value))
              admitsEnterprise(value, json, false) -> CaseEnterprise(json.decodeCase("TimelineIssueEvents.PerformedViaGithubApp.Owner", "CaseEnterprise", Enterprise.serializer(), value))
              else -> CaseSimpleUser(json.decodeCase("TimelineIssueEvents.PerformedViaGithubApp.Owner", "CaseSimpleUser", SimpleUser.serializer(), value))
            }
            "slug" in value -> when {
              admitsEnterprise(value, json, true) -> CaseEnterprise(json.decodeCase("TimelineIssueEvents.PerformedViaGithubApp.Owner", "CaseEnterprise", Enterprise.serializer(), value))
              admitsSimpleUser(value, json, true) -> CaseSimpleUser(json.decodeCase("TimelineIssueEvents.PerformedViaGithubApp.Owner", "CaseSimpleUser", SimpleUser.serializer(), value))
              admitsEnterprise(value, json, false) -> CaseEnterprise(json.decodeCase("TimelineIssueEvents.PerformedViaGithubApp.Owner", "CaseEnterprise", Enterprise.serializer(), value))
              admitsSimpleUser(value, json, false) -> CaseSimpleUser(json.decodeCase("TimelineIssueEvents.PerformedViaGithubApp.Owner", "CaseSimpleUser", SimpleUser.serializer(), value))
              else -> CaseEnterprise(json.decodeCase("TimelineIssueEvents.PerformedViaGithubApp.Owner", "CaseEnterprise", Enterprise.serializer(), value))
            }
            else -> throw UnionSerializationException(value, "expected one of the keys [login, slug]")
          }
        }

        override fun serialize(encoder: Encoder, `value`: Owner) {
          when(value) {
            is CaseSimpleUser -> encoder.encodeSerializableValue(SimpleUser.serializer(), value.value)
            is CaseEnterprise -> encoder.encodeSerializableValue(Enterprise.serializer(), value.value)
          }
        }
      }
    }

    /**
     * The set of permissions for the GitHub app
     */
    @OptIn(ExperimentalSerializationApi::class)
    @KeepGeneratedSerializer
    @Serializable(with = Permissions.Serializer::class)
    public data class Permissions(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val issues: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val checks: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val metadata: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val contents: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val deployments: String? = null,
      public val additional: Map<String, String>? = null,
    ) {
      public object Serializer : KSerializer<Permissions> {
        override val descriptor: SerialDescriptor = generatedSerializer().descriptor

        private val knownNames: Set<String> =
            setOf("issues", "checks", "metadata", "contents", "deployments")

        override fun serialize(encoder: Encoder, `value`: Permissions) {
          val json = (encoder as JsonEncoder).json
          val known = json.encodeToJsonElement(generatedSerializer(), value.copy(additional = null)) as JsonObject
          val content = mutableMapOf<String, JsonElement>()
          known.forEach {
            if (it.key != "additional") {
              content[it.key] = it.value
            }
          }
          value.additional?.forEach {
            require(it.key !in knownNames) {
              "Permissions.additional contains declared JSON property '" + it.key + "'"
            }
            content[it.key] = json.encodeToJsonElement(String.serializer(), it.value)
          }
          encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
        }

        override fun deserialize(decoder: Decoder): Permissions {
          val json = (decoder as JsonDecoder).json
          val element = decoder.decodeSerializableValue(JsonObject.serializer())
          val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
          val additional = (element - knownNames)
            .mapValues { json.decodeFromJsonElement(String.serializer(), it.value) }
            .ifEmpty { null }
          return known.copy(additional = additional)
        }
      }
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ProjectCard(
    public val id: Long,
    public val url: String,
    @SerialName("project_id")
    public val projectId: Long,
    @SerialName("project_url")
    public val projectUrl: String,
    @SerialName("column_name")
    public val columnName: String,
    @SerialName("previous_column_name")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val previousColumnName: String? = null,
  )

  @Serializable
  public data class Rename(
    public val from: String,
    public val to: String,
  )

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Source(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val type: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val issue: Issue? = null,
  )

  @Serializable
  public data class Tree(
    public val sha: String,
    public val url: String,
  )

  @Serializable
  public data class Verification(
    public val verified: Boolean,
    public val reason: String,
    public val signature: String?,
    public val payload: String?,
    @SerialName("verified_at")
    public val verifiedAt: String?,
  )
}
