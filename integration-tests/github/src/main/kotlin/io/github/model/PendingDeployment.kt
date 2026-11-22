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
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Details of a deployment that is waiting for protection rules to pass
 */
@Serializable
public data class PendingDeployment(
  public val environment: Environment,
  @SerialName("wait_timer")
  public val waitTimer: Long,
  @SerialName("wait_timer_started_at")
  public val waitTimerStartedAt: Instant?,
  @SerialName("current_user_can_approve")
  public val currentUserCanApprove: Boolean,
  public val reviewers: List<Reviewers>,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Environment(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val id: Long? = null,
    @SerialName("node_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val nodeId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val name: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val url: String? = null,
    @SerialName("html_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val htmlUrl: String? = null,
  )

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Reviewers(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val type: DeploymentReviewerType? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val reviewer: Reviewer? = null,
  ) {
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Reviewer(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val name: Optional<String> = Optional.Absent,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val email: Optional<String> = Optional.Absent,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val login: String? = null,
      public val id: Long,
      @SerialName("node_id")
      public val nodeId: String,
      @SerialName("avatar_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val avatarUrl: String? = null,
      @SerialName("gravatar_id")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val gravatarId: Optional<String> = Optional.Absent,
      public val url: String,
      @SerialName("html_url")
      public val htmlUrl: String,
      @SerialName("followers_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val followersUrl: String? = null,
      @SerialName("following_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val followingUrl: String? = null,
      @SerialName("gists_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val gistsUrl: String? = null,
      @SerialName("starred_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val starredUrl: String? = null,
      @SerialName("subscriptions_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val subscriptionsUrl: String? = null,
      @SerialName("organizations_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val organizationsUrl: String? = null,
      @SerialName("repos_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val reposUrl: String? = null,
      @SerialName("events_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val eventsUrl: String? = null,
      @SerialName("received_events_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val receivedEventsUrl: String? = null,
      public val type: Type,
      @SerialName("site_admin")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val siteAdmin: Boolean? = null,
      @SerialName("starred_at")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val starredAt: String? = null,
      @SerialName("user_view_type")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val userViewType: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val slug: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val description: Optional<String> = Optional.Absent,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val privacy: String? = null,
      @SerialName("notification_setting")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val notificationSetting: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val permission: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val permissions: Permissions? = null,
      @SerialName("members_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val membersUrl: String? = null,
      @SerialName("repositories_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val repositoriesUrl: String? = null,
      @SerialName("organization_id")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val organizationId: Long? = null,
      @SerialName("enterprise_id")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val enterpriseId: Long? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val parent: Optional<NullableTeamSimple> = Optional.Absent,
    ) {
      @Serializable
      public data class Permissions(
        public val pull: Boolean,
        public val triage: Boolean,
        public val push: Boolean,
        public val maintain: Boolean,
        public val admin: Boolean,
      )

      @Serializable(with = Type.Serializer::class)
      public sealed interface Type {
        public val `value`: String

        @Serializable
        @JvmInline
        public value class CaseString(
          override val `value`: String,
        ) : Type

        @Serializable
        public enum class EnterpriseOrOrganization(
          override val `value`: String,
        ) : Type {
          @SerialName("enterprise")
          Enterprise("enterprise"),
          @SerialName("organization")
          Organization("organization"),
          ;
        }

        public object Serializer : KSerializer<Type> {
          override val descriptor: SerialDescriptor = String.serializer().descriptor

          override fun serialize(encoder: Encoder, `value`: Type) {
            when(value) {
              EnterpriseOrOrganization.Enterprise -> encoder.encodeString("enterprise")
              EnterpriseOrOrganization.Organization -> encoder.encodeString("organization")
              is CaseString -> encoder.encodeString(value.value)
            }
          }

          override fun deserialize(decoder: Decoder): Type = when(val value = decoder.decodeString()) {
            "enterprise" -> EnterpriseOrOrganization.Enterprise
            "organization" -> EnterpriseOrOrganization.Organization
            else -> CaseString(value)
          }
        }
      }
    }
  }
}

internal fun admitsPendingDeployment_Reviewers_Reviewer_Type_EnterpriseOrOrganization(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, PendingDeployment.Reviewers.Reviewer.Type.EnterpriseOrOrganization.serializer().descriptor)
