package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.time.Instant
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Installation
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Installation(
  public val id: Long,
  public val account: Account?,
  @SerialName("repository_selection")
  public val repositorySelection: RepositorySelection,
  @SerialName("access_tokens_url")
  public val accessTokensUrl: String,
  @SerialName("repositories_url")
  public val repositoriesUrl: String,
  @SerialName("html_url")
  public val htmlUrl: String,
  @SerialName("app_id")
  public val appId: Long,
  @SerialName("client_id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val clientId: String? = null,
  @SerialName("target_id")
  public val targetId: Long,
  @SerialName("target_type")
  public val targetType: String,
  public val permissions: AppPermissions,
  public val events: List<String>,
  @SerialName("created_at")
  public val createdAt: Instant,
  @SerialName("updated_at")
  public val updatedAt: Instant,
  @SerialName("single_file_name")
  public val singleFileName: String?,
  @SerialName("has_multiple_single_files")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val hasMultipleSingleFiles: Boolean? = null,
  @SerialName("single_file_paths")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val singleFilePaths: List<String>? = null,
  @SerialName("app_slug")
  public val appSlug: String,
  @SerialName("suspended_by")
  public val suspendedBy: NullableSimpleUser?,
  @SerialName("suspended_at")
  public val suspendedAt: Instant?,
  @SerialName("contact_email")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val contactEmail: Optional<String> = Optional.Absent,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Account(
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
    public val avatarUrl: String,
    @SerialName("gravatar_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val gravatarId: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val url: String? = null,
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
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val type: String? = null,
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
    public val description: Optional<String> = Optional.Absent,
    @SerialName("website_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val websiteUrl: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val slug: String? = null,
    @SerialName("created_at")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val createdAt: Optional<Instant> = Optional.Absent,
    @SerialName("updated_at")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val updatedAt: Optional<Instant> = Optional.Absent,
  )

  @Serializable
  public enum class RepositorySelection(
    public val `value`: String,
  ) {
    @SerialName("all")
    All("all"),
    @SerialName("selected")
    Selected("selected"),
    ;
  }
}
