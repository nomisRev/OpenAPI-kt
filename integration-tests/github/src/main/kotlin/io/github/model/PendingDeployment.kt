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
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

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
    @Serializable(with = Reviewer.Serializer::class)
    public sealed interface Reviewer {
      @Serializable
      @JvmInline
      public value class CaseSimpleUser(
        public val `value`: SimpleUser,
      ) : Reviewer

      @Serializable
      @JvmInline
      public value class CaseTeam(
        public val `value`: Team,
      ) : Reviewer

      public object Serializer : KSerializer<Reviewer> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.github.model.PendingDeployment.Reviewers.Reviewer", PolymorphicKind.SEALED) {
          element("CaseSimpleUser", SimpleUser.serializer().descriptor)
          element("CaseTeam", Team.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): Reviewer {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
            "login" in value -> CaseSimpleUser(json.decodeFromJsonElement(SimpleUser.serializer(), value))
            "slug" in value -> CaseTeam(json.decodeFromJsonElement(Team.serializer(), value))
            else -> throw UnionSerializationException(value, "expected one of the keys [login, slug]")
          }
        }

        override fun serialize(encoder: Encoder, `value`: Reviewer) {
          when(value) {
            is CaseSimpleUser -> encoder.encodeSerializableValue(SimpleUser.serializer(), value.value)
            is CaseTeam -> encoder.encodeSerializableValue(Team.serializer(), value.value)
          }
        }
      }
    }
  }
}
