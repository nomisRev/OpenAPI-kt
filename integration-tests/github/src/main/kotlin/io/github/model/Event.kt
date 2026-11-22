package io.github.model

import kotlin.Boolean
import kotlin.Long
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
 * Event
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Event(
  public val id: String,
  public val type: String?,
  public val actor: Actor,
  public val repo: Repo,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val org: Actor? = null,
  public val payload: Payload,
  public val `public`: Boolean,
  @SerialName("created_at")
  public val createdAt: Instant?,
) {
  @Serializable(with = Payload.Serializer::class)
  public sealed interface Payload {
    @Serializable
    @JvmInline
    public value class CaseCreateEvent(
      public val `value`: CreateEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CaseDeleteEvent(
      public val `value`: DeleteEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CaseDiscussionEvent(
      public val `value`: DiscussionEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CaseIssuesEvent(
      public val `value`: IssuesEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CaseIssueCommentEvent(
      public val `value`: IssueCommentEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CaseForkEvent(
      public val `value`: ForkEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CaseGollumEvent(
      public val `value`: GollumEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CaseMemberEvent(
      public val `value`: MemberEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CasePublicEvent(
      public val `value`: PublicEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CasePushEvent(
      public val `value`: PushEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CasePullRequestEvent(
      public val `value`: PullRequestEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CasePullRequestReviewCommentEvent(
      public val `value`: PullRequestReviewCommentEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CasePullRequestReviewEvent(
      public val `value`: PullRequestReviewEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CaseCommitCommentEvent(
      public val `value`: CommitCommentEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CaseReleaseEvent(
      public val `value`: ReleaseEvent,
    ) : Payload

    @Serializable
    @JvmInline
    public value class CaseWatchEvent(
      public val `value`: WatchEvent,
    ) : Payload

    public object Serializer : KSerializer<Payload> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.model.Event.Payload", PolymorphicKind.SEALED) {
        element("CaseCreateEvent", CreateEvent.serializer().descriptor)
        element("CaseDeleteEvent", DeleteEvent.serializer().descriptor)
        element("CaseDiscussionEvent", DiscussionEvent.serializer().descriptor)
        element("CaseIssuesEvent", IssuesEvent.serializer().descriptor)
        element("CaseIssueCommentEvent", IssueCommentEvent.serializer().descriptor)
        element("CaseForkEvent", ForkEvent.serializer().descriptor)
        element("CaseGollumEvent", GollumEvent.serializer().descriptor)
        element("CaseMemberEvent", MemberEvent.serializer().descriptor)
        element("CasePublicEvent", PublicEvent.serializer().descriptor)
        element("CasePushEvent", PushEvent.serializer().descriptor)
        element("CasePullRequestEvent", PullRequestEvent.serializer().descriptor)
        element("CasePullRequestReviewCommentEvent", PullRequestReviewCommentEvent.serializer().descriptor)
        element("CasePullRequestReviewEvent", PullRequestReviewEvent.serializer().descriptor)
        element("CaseCommitCommentEvent", CommitCommentEvent.serializer().descriptor)
        element("CaseReleaseEvent", ReleaseEvent.serializer().descriptor)
        element("CaseWatchEvent", WatchEvent.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Payload {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        fun admitted(): Payload? = when {
          admitsCreateEvent(value, json) -> CaseCreateEvent(json.decodeCase("Event.Payload", "CaseCreateEvent", CreateEvent.serializer(), value))
          admitsDeleteEvent(value, json) -> CaseDeleteEvent(json.decodeCase("Event.Payload", "CaseDeleteEvent", DeleteEvent.serializer(), value))
          admitsPushEvent(value, json) -> CasePushEvent(json.decodeCase("Event.Payload", "CasePushEvent", PushEvent.serializer(), value))
          admitsDiscussionEvent(value, json) -> CaseDiscussionEvent(json.decodeCase("Event.Payload", "CaseDiscussionEvent", DiscussionEvent.serializer(), value))
          admitsIssueCommentEvent(value, json) -> CaseIssueCommentEvent(json.decodeCase("Event.Payload", "CaseIssueCommentEvent", IssueCommentEvent.serializer(), value))
          admitsIssuesEvent(value, json) -> CaseIssuesEvent(json.decodeCase("Event.Payload", "CaseIssuesEvent", IssuesEvent.serializer(), value))
          admitsForkEvent(value, json) -> CaseForkEvent(json.decodeCase("Event.Payload", "CaseForkEvent", ForkEvent.serializer(), value))
          admitsMemberEvent(value, json) -> CaseMemberEvent(json.decodeCase("Event.Payload", "CaseMemberEvent", MemberEvent.serializer(), value))
          admitsPullRequestEvent(value, json) -> CasePullRequestEvent(json.decodeCase("Event.Payload", "CasePullRequestEvent", PullRequestEvent.serializer(), value))
          admitsPullRequestReviewEvent(value, json) -> CasePullRequestReviewEvent(json.decodeCase("Event.Payload", "CasePullRequestReviewEvent", PullRequestReviewEvent.serializer(), value))
          admitsReleaseEvent(value, json) -> CaseReleaseEvent(json.decodeCase("Event.Payload", "CaseReleaseEvent", ReleaseEvent.serializer(), value))
          admitsPullRequestReviewCommentEvent(value, json) -> CasePullRequestReviewCommentEvent(json.decodeCase("Event.Payload", "CasePullRequestReviewCommentEvent", PullRequestReviewCommentEvent.serializer(), value))
          admitsCommitCommentEvent(value, json) -> CaseCommitCommentEvent(json.decodeCase("Event.Payload", "CaseCommitCommentEvent", CommitCommentEvent.serializer(), value))
          admitsWatchEvent(value, json) -> CaseWatchEvent(json.decodeCase("Event.Payload", "CaseWatchEvent", WatchEvent.serializer(), value))
          admitsGollumEvent(value, json) -> CaseGollumEvent(json.decodeCase("Event.Payload", "CaseGollumEvent", GollumEvent.serializer(), value))
          else -> null
        }
        return when {
          value is JsonObject -> when {
            "ref" in value -> when {
              "ref_type" in value -> when {
                "master_branch" in value -> when {
                  admitsCreateEvent(value, json) -> CaseCreateEvent(json.decodeCase("Event.Payload", "CaseCreateEvent", CreateEvent.serializer(), value))
                  else -> admitted() ?: CaseCreateEvent(json.decodeCase("Event.Payload", "CaseCreateEvent", CreateEvent.serializer(), value))
                }
                else -> when {
                  admitsDeleteEvent(value, json) -> CaseDeleteEvent(json.decodeCase("Event.Payload", "CaseDeleteEvent", DeleteEvent.serializer(), value))
                  else -> admitted() ?: CaseDeleteEvent(json.decodeCase("Event.Payload", "CaseDeleteEvent", DeleteEvent.serializer(), value))
                }
              }
              "repository_id" in value -> when {
                admitsPushEvent(value, json) -> CasePushEvent(json.decodeCase("Event.Payload", "CasePushEvent", PushEvent.serializer(), value))
                else -> admitted() ?: CasePushEvent(json.decodeCase("Event.Payload", "CasePushEvent", PushEvent.serializer(), value))
              }
              else -> CasePublicEvent(json.decodeCase("Event.Payload", "CasePublicEvent", PublicEvent.serializer(), value))
            }
            "action" in value -> when {
              "discussion" in value -> when {
                admitsDiscussionEvent(value, json) -> CaseDiscussionEvent(json.decodeCase("Event.Payload", "CaseDiscussionEvent", DiscussionEvent.serializer(), value))
                else -> admitted() ?: CaseDiscussionEvent(json.decodeCase("Event.Payload", "CaseDiscussionEvent", DiscussionEvent.serializer(), value))
              }
              "issue" in value -> when {
                "comment" in value -> when {
                  admitsIssueCommentEvent(value, json) -> CaseIssueCommentEvent(json.decodeCase("Event.Payload", "CaseIssueCommentEvent", IssueCommentEvent.serializer(), value))
                  else -> admitted() ?: CaseIssueCommentEvent(json.decodeCase("Event.Payload", "CaseIssueCommentEvent", IssueCommentEvent.serializer(), value))
                }
                else -> when {
                  admitsIssuesEvent(value, json) -> CaseIssuesEvent(json.decodeCase("Event.Payload", "CaseIssuesEvent", IssuesEvent.serializer(), value))
                  else -> admitted() ?: CaseIssuesEvent(json.decodeCase("Event.Payload", "CaseIssuesEvent", IssuesEvent.serializer(), value))
                }
              }
              "forkee" in value -> when {
                admitsForkEvent(value, json) -> CaseForkEvent(json.decodeCase("Event.Payload", "CaseForkEvent", ForkEvent.serializer(), value))
                else -> admitted() ?: CaseForkEvent(json.decodeCase("Event.Payload", "CaseForkEvent", ForkEvent.serializer(), value))
              }
              "member" in value -> when {
                admitsMemberEvent(value, json) -> CaseMemberEvent(json.decodeCase("Event.Payload", "CaseMemberEvent", MemberEvent.serializer(), value))
                else -> admitted() ?: CaseMemberEvent(json.decodeCase("Event.Payload", "CaseMemberEvent", MemberEvent.serializer(), value))
              }
              "number" in value -> when {
                admitsPullRequestEvent(value, json) -> CasePullRequestEvent(json.decodeCase("Event.Payload", "CasePullRequestEvent", PullRequestEvent.serializer(), value))
                else -> admitted() ?: CasePullRequestEvent(json.decodeCase("Event.Payload", "CasePullRequestEvent", PullRequestEvent.serializer(), value))
              }
              "review" in value -> when {
                admitsPullRequestReviewEvent(value, json) -> CasePullRequestReviewEvent(json.decodeCase("Event.Payload", "CasePullRequestReviewEvent", PullRequestReviewEvent.serializer(), value))
                else -> admitted() ?: CasePullRequestReviewEvent(json.decodeCase("Event.Payload", "CasePullRequestReviewEvent", PullRequestReviewEvent.serializer(), value))
              }
              "release" in value -> when {
                admitsReleaseEvent(value, json) -> CaseReleaseEvent(json.decodeCase("Event.Payload", "CaseReleaseEvent", ReleaseEvent.serializer(), value))
                else -> admitted() ?: CaseReleaseEvent(json.decodeCase("Event.Payload", "CaseReleaseEvent", ReleaseEvent.serializer(), value))
              }
              "pull_request" in value -> when {
                admitsPullRequestReviewCommentEvent(value, json) -> CasePullRequestReviewCommentEvent(json.decodeCase("Event.Payload", "CasePullRequestReviewCommentEvent", PullRequestReviewCommentEvent.serializer(), value))
                else -> admitted() ?: CasePullRequestReviewCommentEvent(json.decodeCase("Event.Payload", "CasePullRequestReviewCommentEvent", PullRequestReviewCommentEvent.serializer(), value))
              }
              "comment" in value -> when {
                admitsCommitCommentEvent(value, json) -> CaseCommitCommentEvent(json.decodeCase("Event.Payload", "CaseCommitCommentEvent", CommitCommentEvent.serializer(), value))
                else -> admitted() ?: CaseCommitCommentEvent(json.decodeCase("Event.Payload", "CaseCommitCommentEvent", CommitCommentEvent.serializer(), value))
              }
              else -> when {
                admitsWatchEvent(value, json) -> CaseWatchEvent(json.decodeCase("Event.Payload", "CaseWatchEvent", WatchEvent.serializer(), value))
                else -> admitted() ?: CaseWatchEvent(json.decodeCase("Event.Payload", "CaseWatchEvent", WatchEvent.serializer(), value))
              }
            }
            "pages" in value -> when {
              admitsGollumEvent(value, json) -> CaseGollumEvent(json.decodeCase("Event.Payload", "CaseGollumEvent", GollumEvent.serializer(), value))
              else -> admitted() ?: CaseGollumEvent(json.decodeCase("Event.Payload", "CaseGollumEvent", GollumEvent.serializer(), value))
            }
            else -> CasePublicEvent(json.decodeCase("Event.Payload", "CasePublicEvent", PublicEvent.serializer(), value))
          }
          else -> CasePublicEvent(json.decodeCase("Event.Payload", "CasePublicEvent", PublicEvent.serializer(), value))
        }
      }

      override fun serialize(encoder: Encoder, `value`: Payload) {
        when(value) {
          is CaseCreateEvent -> encoder.encodeSerializableValue(CreateEvent.serializer(), value.value)
          is CaseDeleteEvent -> encoder.encodeSerializableValue(DeleteEvent.serializer(), value.value)
          is CaseDiscussionEvent -> encoder.encodeSerializableValue(DiscussionEvent.serializer(), value.value)
          is CaseIssuesEvent -> encoder.encodeSerializableValue(IssuesEvent.serializer(), value.value)
          is CaseIssueCommentEvent -> encoder.encodeSerializableValue(IssueCommentEvent.serializer(), value.value)
          is CaseForkEvent -> encoder.encodeSerializableValue(ForkEvent.serializer(), value.value)
          is CaseGollumEvent -> encoder.encodeSerializableValue(GollumEvent.serializer(), value.value)
          is CaseMemberEvent -> encoder.encodeSerializableValue(MemberEvent.serializer(), value.value)
          is CasePublicEvent -> encoder.encodeSerializableValue(PublicEvent.serializer(), value.value)
          is CasePushEvent -> encoder.encodeSerializableValue(PushEvent.serializer(), value.value)
          is CasePullRequestEvent -> encoder.encodeSerializableValue(PullRequestEvent.serializer(), value.value)
          is CasePullRequestReviewCommentEvent -> encoder.encodeSerializableValue(PullRequestReviewCommentEvent.serializer(), value.value)
          is CasePullRequestReviewEvent -> encoder.encodeSerializableValue(PullRequestReviewEvent.serializer(), value.value)
          is CaseCommitCommentEvent -> encoder.encodeSerializableValue(CommitCommentEvent.serializer(), value.value)
          is CaseReleaseEvent -> encoder.encodeSerializableValue(ReleaseEvent.serializer(), value.value)
          is CaseWatchEvent -> encoder.encodeSerializableValue(WatchEvent.serializer(), value.value)
        }
      }
    }
  }

  @Serializable
  public data class Repo(
    public val id: Long,
    public val name: String,
    public val url: String,
  )
}
