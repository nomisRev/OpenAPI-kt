package io.github.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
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

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class SecretScanningLocation(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val type: Type? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val details: Details? = null,
) {
  @Serializable(with = Details.Serializer::class)
  public sealed interface Details {
    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationCommit(
      public val `value`: SecretScanningLocationCommit,
    ) : Details

    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationWikiCommit(
      public val `value`: SecretScanningLocationWikiCommit,
    ) : Details

    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationIssueTitle(
      public val `value`: SecretScanningLocationIssueTitle,
    ) : Details

    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationIssueBody(
      public val `value`: SecretScanningLocationIssueBody,
    ) : Details

    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationIssueComment(
      public val `value`: SecretScanningLocationIssueComment,
    ) : Details

    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationDiscussionTitle(
      public val `value`: SecretScanningLocationDiscussionTitle,
    ) : Details

    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationDiscussionBody(
      public val `value`: SecretScanningLocationDiscussionBody,
    ) : Details

    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationDiscussionComment(
      public val `value`: SecretScanningLocationDiscussionComment,
    ) : Details

    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationPullRequestTitle(
      public val `value`: SecretScanningLocationPullRequestTitle,
    ) : Details

    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationPullRequestBody(
      public val `value`: SecretScanningLocationPullRequestBody,
    ) : Details

    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationPullRequestComment(
      public val `value`: SecretScanningLocationPullRequestComment,
    ) : Details

    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationPullRequestReview(
      public val `value`: SecretScanningLocationPullRequestReview,
    ) : Details

    @Serializable
    @JvmInline
    public value class CaseSecretScanningLocationPullRequestReviewComment(
      public val `value`: SecretScanningLocationPullRequestReviewComment,
    ) : Details

    public object Serializer : KSerializer<Details> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.model.SecretScanningLocation.Details", PolymorphicKind.SEALED) {
        element("CaseSecretScanningLocationCommit", SecretScanningLocationCommit.serializer().descriptor)
        element("CaseSecretScanningLocationWikiCommit", SecretScanningLocationWikiCommit.serializer().descriptor)
        element("CaseSecretScanningLocationIssueTitle", SecretScanningLocationIssueTitle.serializer().descriptor)
        element("CaseSecretScanningLocationIssueBody", SecretScanningLocationIssueBody.serializer().descriptor)
        element("CaseSecretScanningLocationIssueComment", SecretScanningLocationIssueComment.serializer().descriptor)
        element("CaseSecretScanningLocationDiscussionTitle", SecretScanningLocationDiscussionTitle.serializer().descriptor)
        element("CaseSecretScanningLocationDiscussionBody", SecretScanningLocationDiscussionBody.serializer().descriptor)
        element("CaseSecretScanningLocationDiscussionComment", SecretScanningLocationDiscussionComment.serializer().descriptor)
        element("CaseSecretScanningLocationPullRequestTitle", SecretScanningLocationPullRequestTitle.serializer().descriptor)
        element("CaseSecretScanningLocationPullRequestBody", SecretScanningLocationPullRequestBody.serializer().descriptor)
        element("CaseSecretScanningLocationPullRequestComment", SecretScanningLocationPullRequestComment.serializer().descriptor)
        element("CaseSecretScanningLocationPullRequestReview", SecretScanningLocationPullRequestReview.serializer().descriptor)
        element("CaseSecretScanningLocationPullRequestReviewComment", SecretScanningLocationPullRequestReviewComment.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Details {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        fun admitted(exact: Boolean): Details? = when {
          admitsSecretScanningLocationCommit(value, json, exact) -> CaseSecretScanningLocationCommit(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationCommit", SecretScanningLocationCommit.serializer(), value))
          admitsSecretScanningLocationWikiCommit(value, json, exact) -> CaseSecretScanningLocationWikiCommit(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationWikiCommit", SecretScanningLocationWikiCommit.serializer(), value))
          admitsSecretScanningLocationIssueTitle(value, json, exact) -> CaseSecretScanningLocationIssueTitle(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationIssueTitle", SecretScanningLocationIssueTitle.serializer(), value))
          admitsSecretScanningLocationIssueBody(value, json, exact) -> CaseSecretScanningLocationIssueBody(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationIssueBody", SecretScanningLocationIssueBody.serializer(), value))
          admitsSecretScanningLocationIssueComment(value, json, exact) -> CaseSecretScanningLocationIssueComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationIssueComment", SecretScanningLocationIssueComment.serializer(), value))
          admitsSecretScanningLocationDiscussionTitle(value, json, exact) -> CaseSecretScanningLocationDiscussionTitle(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationDiscussionTitle", SecretScanningLocationDiscussionTitle.serializer(), value))
          admitsSecretScanningLocationDiscussionBody(value, json, exact) -> CaseSecretScanningLocationDiscussionBody(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationDiscussionBody", SecretScanningLocationDiscussionBody.serializer(), value))
          admitsSecretScanningLocationDiscussionComment(value, json, exact) -> CaseSecretScanningLocationDiscussionComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationDiscussionComment", SecretScanningLocationDiscussionComment.serializer(), value))
          admitsSecretScanningLocationPullRequestTitle(value, json, exact) -> CaseSecretScanningLocationPullRequestTitle(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestTitle", SecretScanningLocationPullRequestTitle.serializer(), value))
          admitsSecretScanningLocationPullRequestBody(value, json, exact) -> CaseSecretScanningLocationPullRequestBody(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestBody", SecretScanningLocationPullRequestBody.serializer(), value))
          admitsSecretScanningLocationPullRequestComment(value, json, exact) -> CaseSecretScanningLocationPullRequestComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestComment", SecretScanningLocationPullRequestComment.serializer(), value))
          admitsSecretScanningLocationPullRequestReview(value, json, exact) -> CaseSecretScanningLocationPullRequestReview(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestReview", SecretScanningLocationPullRequestReview.serializer(), value))
          admitsSecretScanningLocationPullRequestReviewComment(value, json, exact) -> CaseSecretScanningLocationPullRequestReviewComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestReviewComment", SecretScanningLocationPullRequestReviewComment.serializer(), value))
          else -> null
        }
        return when {
          value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
          "path" in value -> when {
            "blob_url" in value -> when {
              admitsSecretScanningLocationCommit(value, json, true) -> CaseSecretScanningLocationCommit(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationCommit", SecretScanningLocationCommit.serializer(), value))
              else -> admitted(true) ?: when {
                admitsSecretScanningLocationCommit(value, json, false) -> CaseSecretScanningLocationCommit(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationCommit", SecretScanningLocationCommit.serializer(), value))
                else -> admitted(false) ?: CaseSecretScanningLocationCommit(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationCommit", SecretScanningLocationCommit.serializer(), value))
              }
            }
            "page_url" in value -> when {
              admitsSecretScanningLocationWikiCommit(value, json, true) -> CaseSecretScanningLocationWikiCommit(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationWikiCommit", SecretScanningLocationWikiCommit.serializer(), value))
              else -> admitted(true) ?: when {
                admitsSecretScanningLocationWikiCommit(value, json, false) -> CaseSecretScanningLocationWikiCommit(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationWikiCommit", SecretScanningLocationWikiCommit.serializer(), value))
                else -> admitted(false) ?: CaseSecretScanningLocationWikiCommit(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationWikiCommit", SecretScanningLocationWikiCommit.serializer(), value))
              }
            }
            else -> throw UnionSerializationException(value, "expected one of the keys [blob_url, page_url]")
          }
          "issue_title_url" in value -> when {
            admitsSecretScanningLocationIssueTitle(value, json, true) -> CaseSecretScanningLocationIssueTitle(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationIssueTitle", SecretScanningLocationIssueTitle.serializer(), value))
            else -> admitted(true) ?: when {
              admitsSecretScanningLocationIssueTitle(value, json, false) -> CaseSecretScanningLocationIssueTitle(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationIssueTitle", SecretScanningLocationIssueTitle.serializer(), value))
              else -> admitted(false) ?: CaseSecretScanningLocationIssueTitle(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationIssueTitle", SecretScanningLocationIssueTitle.serializer(), value))
            }
          }
          "issue_body_url" in value -> when {
            admitsSecretScanningLocationIssueBody(value, json, true) -> CaseSecretScanningLocationIssueBody(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationIssueBody", SecretScanningLocationIssueBody.serializer(), value))
            else -> admitted(true) ?: when {
              admitsSecretScanningLocationIssueBody(value, json, false) -> CaseSecretScanningLocationIssueBody(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationIssueBody", SecretScanningLocationIssueBody.serializer(), value))
              else -> admitted(false) ?: CaseSecretScanningLocationIssueBody(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationIssueBody", SecretScanningLocationIssueBody.serializer(), value))
            }
          }
          "issue_comment_url" in value -> when {
            admitsSecretScanningLocationIssueComment(value, json, true) -> CaseSecretScanningLocationIssueComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationIssueComment", SecretScanningLocationIssueComment.serializer(), value))
            else -> admitted(true) ?: when {
              admitsSecretScanningLocationIssueComment(value, json, false) -> CaseSecretScanningLocationIssueComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationIssueComment", SecretScanningLocationIssueComment.serializer(), value))
              else -> admitted(false) ?: CaseSecretScanningLocationIssueComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationIssueComment", SecretScanningLocationIssueComment.serializer(), value))
            }
          }
          "discussion_title_url" in value -> when {
            admitsSecretScanningLocationDiscussionTitle(value, json, true) -> CaseSecretScanningLocationDiscussionTitle(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationDiscussionTitle", SecretScanningLocationDiscussionTitle.serializer(), value))
            else -> admitted(true) ?: when {
              admitsSecretScanningLocationDiscussionTitle(value, json, false) -> CaseSecretScanningLocationDiscussionTitle(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationDiscussionTitle", SecretScanningLocationDiscussionTitle.serializer(), value))
              else -> admitted(false) ?: CaseSecretScanningLocationDiscussionTitle(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationDiscussionTitle", SecretScanningLocationDiscussionTitle.serializer(), value))
            }
          }
          "discussion_body_url" in value -> when {
            admitsSecretScanningLocationDiscussionBody(value, json, true) -> CaseSecretScanningLocationDiscussionBody(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationDiscussionBody", SecretScanningLocationDiscussionBody.serializer(), value))
            else -> admitted(true) ?: when {
              admitsSecretScanningLocationDiscussionBody(value, json, false) -> CaseSecretScanningLocationDiscussionBody(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationDiscussionBody", SecretScanningLocationDiscussionBody.serializer(), value))
              else -> admitted(false) ?: CaseSecretScanningLocationDiscussionBody(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationDiscussionBody", SecretScanningLocationDiscussionBody.serializer(), value))
            }
          }
          "discussion_comment_url" in value -> when {
            admitsSecretScanningLocationDiscussionComment(value, json, true) -> CaseSecretScanningLocationDiscussionComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationDiscussionComment", SecretScanningLocationDiscussionComment.serializer(), value))
            else -> admitted(true) ?: when {
              admitsSecretScanningLocationDiscussionComment(value, json, false) -> CaseSecretScanningLocationDiscussionComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationDiscussionComment", SecretScanningLocationDiscussionComment.serializer(), value))
              else -> admitted(false) ?: CaseSecretScanningLocationDiscussionComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationDiscussionComment", SecretScanningLocationDiscussionComment.serializer(), value))
            }
          }
          "pull_request_title_url" in value -> when {
            admitsSecretScanningLocationPullRequestTitle(value, json, true) -> CaseSecretScanningLocationPullRequestTitle(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestTitle", SecretScanningLocationPullRequestTitle.serializer(), value))
            else -> admitted(true) ?: when {
              admitsSecretScanningLocationPullRequestTitle(value, json, false) -> CaseSecretScanningLocationPullRequestTitle(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestTitle", SecretScanningLocationPullRequestTitle.serializer(), value))
              else -> admitted(false) ?: CaseSecretScanningLocationPullRequestTitle(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestTitle", SecretScanningLocationPullRequestTitle.serializer(), value))
            }
          }
          "pull_request_body_url" in value -> when {
            admitsSecretScanningLocationPullRequestBody(value, json, true) -> CaseSecretScanningLocationPullRequestBody(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestBody", SecretScanningLocationPullRequestBody.serializer(), value))
            else -> admitted(true) ?: when {
              admitsSecretScanningLocationPullRequestBody(value, json, false) -> CaseSecretScanningLocationPullRequestBody(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestBody", SecretScanningLocationPullRequestBody.serializer(), value))
              else -> admitted(false) ?: CaseSecretScanningLocationPullRequestBody(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestBody", SecretScanningLocationPullRequestBody.serializer(), value))
            }
          }
          "pull_request_comment_url" in value -> when {
            admitsSecretScanningLocationPullRequestComment(value, json, true) -> CaseSecretScanningLocationPullRequestComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestComment", SecretScanningLocationPullRequestComment.serializer(), value))
            else -> admitted(true) ?: when {
              admitsSecretScanningLocationPullRequestComment(value, json, false) -> CaseSecretScanningLocationPullRequestComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestComment", SecretScanningLocationPullRequestComment.serializer(), value))
              else -> admitted(false) ?: CaseSecretScanningLocationPullRequestComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestComment", SecretScanningLocationPullRequestComment.serializer(), value))
            }
          }
          "pull_request_review_url" in value -> when {
            admitsSecretScanningLocationPullRequestReview(value, json, true) -> CaseSecretScanningLocationPullRequestReview(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestReview", SecretScanningLocationPullRequestReview.serializer(), value))
            else -> admitted(true) ?: when {
              admitsSecretScanningLocationPullRequestReview(value, json, false) -> CaseSecretScanningLocationPullRequestReview(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestReview", SecretScanningLocationPullRequestReview.serializer(), value))
              else -> admitted(false) ?: CaseSecretScanningLocationPullRequestReview(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestReview", SecretScanningLocationPullRequestReview.serializer(), value))
            }
          }
          "pull_request_review_comment_url" in value -> when {
            admitsSecretScanningLocationPullRequestReviewComment(value, json, true) -> CaseSecretScanningLocationPullRequestReviewComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestReviewComment", SecretScanningLocationPullRequestReviewComment.serializer(), value))
            else -> admitted(true) ?: when {
              admitsSecretScanningLocationPullRequestReviewComment(value, json, false) -> CaseSecretScanningLocationPullRequestReviewComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestReviewComment", SecretScanningLocationPullRequestReviewComment.serializer(), value))
              else -> admitted(false) ?: CaseSecretScanningLocationPullRequestReviewComment(json.decodeCase("SecretScanningLocation.Details", "CaseSecretScanningLocationPullRequestReviewComment", SecretScanningLocationPullRequestReviewComment.serializer(), value))
            }
          }
          else -> throw UnionSerializationException(value, "expected one of the keys [path, issue_title_url, issue_body_url, issue_comment_url, discussion_title_url, discussion_body_url, discussion_comment_url, pull_request_title_url, pull_request_body_url, pull_request_comment_url, pull_request_review_url, pull_request_review_comment_url]")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Details) {
        when(value) {
          is CaseSecretScanningLocationCommit -> encoder.encodeSerializableValue(SecretScanningLocationCommit.serializer(), value.value)
          is CaseSecretScanningLocationWikiCommit -> encoder.encodeSerializableValue(SecretScanningLocationWikiCommit.serializer(), value.value)
          is CaseSecretScanningLocationIssueTitle -> encoder.encodeSerializableValue(SecretScanningLocationIssueTitle.serializer(), value.value)
          is CaseSecretScanningLocationIssueBody -> encoder.encodeSerializableValue(SecretScanningLocationIssueBody.serializer(), value.value)
          is CaseSecretScanningLocationIssueComment -> encoder.encodeSerializableValue(SecretScanningLocationIssueComment.serializer(), value.value)
          is CaseSecretScanningLocationDiscussionTitle -> encoder.encodeSerializableValue(SecretScanningLocationDiscussionTitle.serializer(), value.value)
          is CaseSecretScanningLocationDiscussionBody -> encoder.encodeSerializableValue(SecretScanningLocationDiscussionBody.serializer(), value.value)
          is CaseSecretScanningLocationDiscussionComment -> encoder.encodeSerializableValue(SecretScanningLocationDiscussionComment.serializer(), value.value)
          is CaseSecretScanningLocationPullRequestTitle -> encoder.encodeSerializableValue(SecretScanningLocationPullRequestTitle.serializer(), value.value)
          is CaseSecretScanningLocationPullRequestBody -> encoder.encodeSerializableValue(SecretScanningLocationPullRequestBody.serializer(), value.value)
          is CaseSecretScanningLocationPullRequestComment -> encoder.encodeSerializableValue(SecretScanningLocationPullRequestComment.serializer(), value.value)
          is CaseSecretScanningLocationPullRequestReview -> encoder.encodeSerializableValue(SecretScanningLocationPullRequestReview.serializer(), value.value)
          is CaseSecretScanningLocationPullRequestReviewComment -> encoder.encodeSerializableValue(SecretScanningLocationPullRequestReviewComment.serializer(), value.value)
        }
      }
    }
  }

  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("commit")
    Commit("commit"),
    @SerialName("wiki_commit")
    WikiCommit("wiki_commit"),
    @SerialName("issue_title")
    IssueTitle("issue_title"),
    @SerialName("issue_body")
    IssueBody("issue_body"),
    @SerialName("issue_comment")
    IssueComment("issue_comment"),
    @SerialName("discussion_title")
    DiscussionTitle("discussion_title"),
    @SerialName("discussion_body")
    DiscussionBody("discussion_body"),
    @SerialName("discussion_comment")
    DiscussionComment("discussion_comment"),
    @SerialName("pull_request_title")
    PullRequestTitle("pull_request_title"),
    @SerialName("pull_request_body")
    PullRequestBody("pull_request_body"),
    @SerialName("pull_request_comment")
    PullRequestComment("pull_request_comment"),
    @SerialName("pull_request_review")
    PullRequestReview("pull_request_review"),
    @SerialName("pull_request_review_comment")
    PullRequestReviewComment("pull_request_review_comment"),
    ;
  }
}
