package io.github.api

import io.github.model.BasicError
import io.github.model.Codespace
import io.github.model.CodespaceExportDetails
import io.github.model.CodespaceMachine
import io.github.model.CodespaceWithFullRepository
import io.github.model.CodespacesSecret
import io.github.model.CodespacesUserPublicKey
import io.github.model.EmptyObject
import io.github.model.FullRepository
import io.github.model.GpgKey
import io.github.model.Installation
import io.github.model.InteractionLimit
import io.github.model.InteractionLimitResponse
import io.github.model.Issue
import io.github.model.Key
import io.github.model.Migration
import io.github.model.MinimalRepository
import io.github.model.Optional
import io.github.model.OrgMembership
import io.github.model.OrganizationSimple
import io.github.model.Package
import io.github.model.PackageVersion
import io.github.model.PrivateUser
import io.github.model.ProjectsV2ItemSimple
import io.github.model.Repository
import io.github.model.RepositoryInvitation
import io.github.model.ScimError
import io.github.model.SimpleUser
import io.github.model.SocialAccount
import io.github.model.SshSigningKey
import io.github.model.StarredRepository
import io.github.model.TeamFull
import io.github.model.UserMarketplacePurchase
import io.github.model.ValidationError
import io.github.model.admitsBoolean
import io.github.model.admitsEnum
import io.github.model.admitsInteractionLimitResponse
import io.github.model.admitsKeys
import io.github.model.admitsLong
import io.github.model.admitsOptional
import io.github.model.admitsOptionalEnum
import io.github.model.admitsRequired
import io.github.model.admitsString
import io.github.model.admitsUnit
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.delete
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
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
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

public class User internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val patch: Patch = Patch(__client)

  public val blocks: Blocks = Blocks(__client)

  public val codespaces: Codespaces = Codespaces(__client)

  public val docker: Docker = Docker(__client)

  public val email: Email = Email(__client)

  public val emails: Emails = Emails(__client)

  public val followers: Followers = Followers(__client)

  public val following: Following = Following(__client)

  public val gpgKeys: GpgKeys = GpgKeys(__client)

  public val installations: Installations = Installations(__client)

  public val interactionLimits: InteractionLimits = InteractionLimits(__client)

  public val issues: Issues = Issues(__client)

  public val keys: Keys = Keys(__client)

  public val marketplacePurchases: MarketplacePurchases = MarketplacePurchases(__client)

  public val memberships: Memberships = Memberships(__client)

  public val migrations: Migrations = Migrations(__client)

  public val orgs: Orgs = Orgs(__client)

  public val packages: Packages = Packages(__client)

  public val publicEmails: PublicEmails = PublicEmails(__client)

  public val repos: Repos = Repos(__client)

  public val repositoryInvitations: RepositoryInvitations = RepositoryInvitations(__client)

  public val socialAccounts: SocialAccounts = SocialAccounts(__client)

  public val sshSigningKeys: SshSigningKeys = SshSigningKeys(__client)

  public val starred: Starred = Starred(__client)

  public val subscriptions: Subscriptions = Subscriptions(__client)

  public val teams: Teams = Teams(__client)

  public fun accountId(accountId: Long): AccountIdPath = AccountIdPath(__client, accountId)

  public fun userId(userId: String): UserIdPath = UserIdPath(__client, userId)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("user") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> response.body<Response.Ok>()
        304 -> Response.NotModified
        401 -> Response.Unauthorized(response.body())
        403 -> Response.Forbidden(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      @OptIn(ExperimentalSerializationApi::class)
      @JsonClassDiscriminator("user_view_type")
      @Serializable
      public sealed interface Ok : Response {
        /**
         * Private User
         */
        @SerialName("private")
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Private(
          public val login: String,
          public val id: Long,
          @SerialName("node_id")
          public val nodeId: String,
          @SerialName("avatar_url")
          public val avatarUrl: String,
          @SerialName("gravatar_id")
          public val gravatarId: String?,
          public val url: String,
          @SerialName("html_url")
          public val htmlUrl: String,
          @SerialName("followers_url")
          public val followersUrl: String,
          @SerialName("following_url")
          public val followingUrl: String,
          @SerialName("gists_url")
          public val gistsUrl: String,
          @SerialName("starred_url")
          public val starredUrl: String,
          @SerialName("subscriptions_url")
          public val subscriptionsUrl: String,
          @SerialName("organizations_url")
          public val organizationsUrl: String,
          @SerialName("repos_url")
          public val reposUrl: String,
          @SerialName("events_url")
          public val eventsUrl: String,
          @SerialName("received_events_url")
          public val receivedEventsUrl: String,
          public val type: String,
          @SerialName("site_admin")
          public val siteAdmin: Boolean,
          public val name: String?,
          public val company: String?,
          public val blog: String?,
          public val location: String?,
          public val email: String?,
          @SerialName("notification_email")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val notificationEmail: Optional<String> = Optional.Absent,
          public val hireable: Boolean?,
          public val bio: String?,
          @SerialName("twitter_username")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val twitterUsername: Optional<String> = Optional.Absent,
          @SerialName("public_repos")
          public val publicRepos: Long,
          @SerialName("public_gists")
          public val publicGists: Long,
          public val followers: Long,
          public val following: Long,
          @SerialName("created_at")
          public val createdAt: Instant,
          @SerialName("updated_at")
          public val updatedAt: Instant,
          @SerialName("private_gists")
          public val privateGists: Long,
          @SerialName("total_private_repos")
          public val totalPrivateRepos: Long,
          @SerialName("owned_private_repos")
          public val ownedPrivateRepos: Long,
          @SerialName("disk_usage")
          public val diskUsage: Long,
          public val collaborators: Long,
          @SerialName("two_factor_authentication")
          public val twoFactorAuthentication: Boolean,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val plan: Plan? = null,
          @SerialName("business_plus")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val businessPlus: Boolean? = null,
          @SerialName("ldap_dn")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val ldapDn: String? = null,
        ) : Ok {
          @Serializable
          public data class Plan(
            public val collaborators: Long,
            public val name: String,
            public val space: Long,
            @SerialName("private_repos")
            public val privateRepos: Long,
          )
        }

        /**
         * Public User
         */
        @SerialName("public")
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Public(
          public val login: String,
          public val id: Long,
          @SerialName("node_id")
          public val nodeId: String,
          @SerialName("avatar_url")
          public val avatarUrl: String,
          @SerialName("gravatar_id")
          public val gravatarId: String?,
          public val url: String,
          @SerialName("html_url")
          public val htmlUrl: String,
          @SerialName("followers_url")
          public val followersUrl: String,
          @SerialName("following_url")
          public val followingUrl: String,
          @SerialName("gists_url")
          public val gistsUrl: String,
          @SerialName("starred_url")
          public val starredUrl: String,
          @SerialName("subscriptions_url")
          public val subscriptionsUrl: String,
          @SerialName("organizations_url")
          public val organizationsUrl: String,
          @SerialName("repos_url")
          public val reposUrl: String,
          @SerialName("events_url")
          public val eventsUrl: String,
          @SerialName("received_events_url")
          public val receivedEventsUrl: String,
          public val type: String,
          @SerialName("site_admin")
          public val siteAdmin: Boolean,
          public val name: String?,
          public val company: String?,
          public val blog: String?,
          public val location: String?,
          public val email: String?,
          @SerialName("notification_email")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val notificationEmail: Optional<String> = Optional.Absent,
          public val hireable: Boolean?,
          public val bio: String?,
          @SerialName("twitter_username")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val twitterUsername: Optional<String> = Optional.Absent,
          @SerialName("public_repos")
          public val publicRepos: Long,
          @SerialName("public_gists")
          public val publicGists: Long,
          public val followers: Long,
          public val following: Long,
          @SerialName("created_at")
          public val createdAt: Instant,
          @SerialName("updated_at")
          public val updatedAt: Instant,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val plan: Plan? = null,
          @SerialName("private_gists")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val privateGists: Long? = null,
          @SerialName("total_private_repos")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val totalPrivateRepos: Long? = null,
          @SerialName("owned_private_repos")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val ownedPrivateRepos: Long? = null,
          @SerialName("disk_usage")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val diskUsage: Long? = null,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val collaborators: Long? = null,
        ) : Ok {
          @Serializable
          public data class Plan(
            public val collaborators: Long,
            public val name: String,
            public val space: Long,
            @SerialName("private_repos")
            public val privateRepos: Long,
          )
        }
      }

      public data object NotModified : Response

      public data class Unauthorized(
        public val `value`: BasicError,
      ) : Response

      public data class Forbidden(
        public val `value`: BasicError,
      ) : Response
    }
  }

  public class Patch internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.patch("user") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        304 -> Response.NotModified
        401 -> Response.Unauthorized(response.body())
        403 -> Response.Forbidden(response.body())
        404 -> Response.NotFound(response.body())
        422 -> Response.UnprocessableEntity(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    public suspend operator fun invoke(
      name: String? = null,
      email: String? = null,
      blog: String? = null,
      twitterUsername: Optional<String> = Optional.Absent,
      company: String? = null,
      location: String? = null,
      hireable: Boolean? = null,
      bio: String? = null,
    ): Response {
      val response = __client.patch("user") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        contentType(ContentType.Application.Json)
        setBody(Body(name = name, email = email, blog = blog, twitterUsername = twitterUsername, company = company, location = location, hireable = hireable, bio = bio))
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        304 -> Response.NotModified
        401 -> Response.Unauthorized(response.body())
        403 -> Response.Forbidden(response.body())
        404 -> Response.NotFound(response.body())
        422 -> Response.UnprocessableEntity(response.body())
        else -> throw ResponseException(response, "")
      }
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    internal data class Body(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val name: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val email: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val blog: String? = null,
      @SerialName("twitter_username")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val twitterUsername: Optional<String> = Optional.Absent,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val company: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val location: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val hireable: Boolean? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val bio: String? = null,
    )

    public sealed interface Response {
      public data class Ok(
        public val `value`: PrivateUser,
      ) : Response

      public data object NotModified : Response

      public data class Unauthorized(
        public val `value`: BasicError,
      ) : Response

      public data class Forbidden(
        public val `value`: BasicError,
      ) : Response

      public data class NotFound(
        public val `value`: BasicError,
      ) : Response

      public data class UnprocessableEntity(
        public val `value`: ValidationError,
      ) : Response
    }
  }

  public class Blocks internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public fun username(username: String): UsernamePath = UsernamePath(__client, username)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/blocks") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<SimpleUser>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }

    public class UsernamePath internal constructor(
      private val __client: HttpClient,
      private val _username: String,
    ) {
      public val delete: Delete = Delete(__client, _username)

      public val `get`: Get = Get(__client, _username)

      public val put: Put = Put(__client, _username)

      public class Delete internal constructor(
        private val __client: HttpClient,
        private val _username: String,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.delete("user/blocks/${checkedPathSegment(this._username.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            204 -> Response.NoContent
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data object NoContent : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _username: String,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.get("user/blocks/${checkedPathSegment(this._username.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            204 -> Response.NoContent
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data object NoContent : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Put internal constructor(
        private val __client: HttpClient,
        private val _username: String,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.put("user/blocks/${checkedPathSegment(this._username.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            204 -> Response.NoContent
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            422 -> Response.UnprocessableEntity(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data object NoContent : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response

          public data class UnprocessableEntity(
            public val `value`: ValidationError,
          ) : Response
        }
      }
    }
  }

  public class Codespaces internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public val secrets: Secrets = Secrets(__client)

    public fun codespaceName(codespaceName: String): CodespaceNamePath = CodespaceNamePath(__client, codespaceName)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        perPage: Long? = null,
        page: Long? = null,
        repositoryId: Long? = null,
      ): Response {
        val response = __client.get("user/codespaces") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
          if (repositoryId != null) {
            this.url.encodedParameters.append("repository_id", repositoryId.toString())
          }
        }
        return when (response.status.value) {
          200 -> response.body<Response.Ok>()
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          500 -> Response.InternalServerError(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        @Serializable
        public data class Ok(
          @SerialName("total_count")
          public val totalCount: Long,
          public val codespaces: List<Codespace>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response

        public data class InternalServerError(
          public val `value`: BasicError,
        ) : Response
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(body: One): Response {
        val response = __client.post("user/codespaces") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body())
          202 -> Response.Accepted(response.body())
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          503 -> response.body<Response.ServiceUnavailable>()
          else -> throw ResponseException(response, "")
        }
      }

      public suspend operator fun invoke(body: Two): Response {
        val response = __client.post("user/codespaces") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body())
          202 -> Response.Accepted(response.body())
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          503 -> response.body<Response.ServiceUnavailable>()
          else -> throw ResponseException(response, "")
        }
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class One(
        @SerialName("repository_id")
        public val repositoryId: Long,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val ref: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val location: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val geo: Geo? = null,
        @SerialName("client_ip")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val clientIp: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val machine: String? = null,
        @SerialName("devcontainer_path")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val devcontainerPath: String? = null,
        @SerialName("multi_repo_permissions_opt_out")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val multiRepoPermissionsOptOut: Boolean? = null,
        @SerialName("working_directory")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val workingDirectory: String? = null,
        @SerialName("idle_timeout_minutes")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val idleTimeoutMinutes: Long? = null,
        @SerialName("display_name")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val displayName: String? = null,
        @SerialName("retention_period_minutes")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val retentionPeriodMinutes: Long? = null,
      ) {
        @Serializable
        public enum class Geo {
          EuropeWest,
          SoutheastAsia,
          UsEast,
          UsWest,
        }
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Two(
        @SerialName("pull_request")
        public val pullRequest: PullRequest,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val location: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val geo: One.Geo? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val machine: String? = null,
        @SerialName("devcontainer_path")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val devcontainerPath: String? = null,
        @SerialName("working_directory")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val workingDirectory: String? = null,
        @SerialName("idle_timeout_minutes")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val idleTimeoutMinutes: Long? = null,
      ) {
        /**
         * Pull request number for this codespace
         */
        @Serializable
        public data class PullRequest(
          @SerialName("pull_request_number")
          public val pullRequestNumber: Long,
          @SerialName("repository_id")
          public val repositoryId: Long,
        )
      }

      public sealed interface Response {
        public data class Created(
          public val `value`: Codespace,
        ) : Response

        public data class Accepted(
          public val `value`: Codespace,
        ) : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response

        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class ServiceUnavailable(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val code: String? = null,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val message: String? = null,
          @SerialName("documentation_url")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val documentationUrl: String? = null,
        ) : Response
      }
    }

    public class Secrets internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public val publicKey: PublicKey = PublicKey(__client)

      public fun secretName(secretName: String): SecretNamePath = SecretNamePath(__client, secretName)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
          val response = __client.get("user/codespaces/secrets") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (perPage != null) {
              this.url.encodedParameters.append("per_page", perPage.toString())
            }
            if (page != null) {
              this.url.encodedParameters.append("page", page.toString())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }

        @Serializable
        public data class Response(
          @SerialName("total_count")
          public val totalCount: Long,
          public val secrets: List<CodespacesSecret>,
        )
      }

      public class PublicKey internal constructor(
        private val __client: HttpClient,
      ) {
        public val `get`: Get = Get(__client)

        public class Get internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(): CodespacesUserPublicKey {
            val response = __client.get("user/codespaces/secrets/public-key") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }
      }

      public class SecretNamePath internal constructor(
        private val __client: HttpClient,
        private val _secretName: String,
      ) {
        public val delete: Delete = Delete(__client, _secretName)

        public val `get`: Get = Get(__client, _secretName)

        public val put: Put = Put(__client, _secretName)

        public val repositories: Repositories = Repositories(__client, _secretName)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _secretName: String,
        ) {
          public suspend operator fun invoke() {
            val response = __client.delete("user/codespaces/secrets/${checkedPathSegment(this._secretName.encodeURLParameter())}")
            if (response.status.value != 204) throw ResponseException(response, "")
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _secretName: String,
        ) {
          public suspend operator fun invoke(): CodespacesSecret {
            val response = __client.get("user/codespaces/secrets/${checkedPathSegment(this._secretName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Put internal constructor(
          private val __client: HttpClient,
          private val _secretName: String,
        ) {
          public suspend operator fun invoke(
            encryptedValue: String? = null,
            keyId: String,
            selectedRepositoryIds: List<SelectedRepositoryIds>? = null,
          ): Response {
            val response = __client.put("user/codespaces/secrets/${checkedPathSegment(this._secretName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              contentType(ContentType.Application.Json)
              setBody(Body(encryptedValue = encryptedValue, keyId = keyId, selectedRepositoryIds = selectedRepositoryIds))
            }
            return when (response.status.value) {
              201 -> Response.Created(response.body())
              204 -> Response.NoContent
              404 -> Response.NotFound(response.body())
              422 -> Response.UnprocessableEntity(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          @Serializable(with = SelectedRepositoryIds.Serializer::class)
          public sealed interface SelectedRepositoryIds {
            @Serializable
            @JvmInline
            public value class CaseLong(
              public val `value`: Long,
            ) : SelectedRepositoryIds

            @Serializable
            @JvmInline
            public value class CaseString(
              public val `value`: String,
            ) : SelectedRepositoryIds

            public object Serializer : KSerializer<SelectedRepositoryIds> {
              @OptIn(
                InternalSerializationApi::class,
                ExperimentalSerializationApi::class,
              )
              override val descriptor: SerialDescriptor =
                  buildSerialDescriptor("io.github.api.User.Codespaces.Secrets.SecretNamePath.Put.SelectedRepositoryIds", PolymorphicKind.SEALED) {
                element("CaseLong", Long.serializer().descriptor)
                element("CaseString", String.serializer().descriptor)
              }

              override fun deserialize(decoder: Decoder): SelectedRepositoryIds {
                val value = decoder.decodeSerializableValue(JsonElement.serializer())
                val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
                return when {
                  value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("User.Codespaces.Secrets.SecretNamePath.Put.SelectedRepositoryIds", "CaseString", String.serializer(), value))
                  value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("User.Codespaces.Secrets.SecretNamePath.Put.SelectedRepositoryIds", "CaseLong", Long.serializer(), value))
                  else -> throw UnionSerializationException(value, "expected a string or a number")
                }
              }

              override fun serialize(encoder: Encoder, `value`: SelectedRepositoryIds) {
                when(value) {
                  is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
                  is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
                }
              }
            }
          }

          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          internal data class Body(
            @SerialName("encrypted_value")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val encryptedValue: String? = null,
            @SerialName("key_id")
            public val keyId: String,
            @SerialName("selected_repository_ids")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val selectedRepositoryIds: List<SelectedRepositoryIds>? = null,
          )

          public sealed interface Response {
            public data class Created(
              public val `value`: EmptyObject,
            ) : Response

            public data object NoContent : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response

            public data class UnprocessableEntity(
              public val `value`: ValidationError,
            ) : Response
          }
        }

        public class Repositories internal constructor(
          private val __client: HttpClient,
          private val _secretName: String,
        ) {
          public val `get`: Get = Get(__client, _secretName)

          public val put: Put = Put(__client, _secretName)

          public fun repositoryId(repositoryId: Long): RepositoryIdPath = RepositoryIdPath(__client, _secretName, repositoryId)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _secretName: String,
          ) {
            public suspend operator fun invoke(): Response {
              val response = __client.get("user/codespaces/secrets/${checkedPathSegment(this._secretName.encodeURLParameter())}/repositories") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
              }
              return when (response.status.value) {
                200 -> response.body<Response.Ok>()
                401 -> Response.Unauthorized(response.body())
                403 -> Response.Forbidden(response.body())
                404 -> Response.NotFound(response.body())
                500 -> Response.InternalServerError(response.body())
                else -> throw ResponseException(response, "")
              }
            }

            public sealed interface Response {
              @Serializable
              public data class Ok(
                @SerialName("total_count")
                public val totalCount: Long,
                public val repositories: List<MinimalRepository>,
              ) : Response

              public data class Unauthorized(
                public val `value`: BasicError,
              ) : Response

              public data class Forbidden(
                public val `value`: BasicError,
              ) : Response

              public data class NotFound(
                public val `value`: BasicError,
              ) : Response

              public data class InternalServerError(
                public val `value`: BasicError,
              ) : Response
            }
          }

          public class Put internal constructor(
            private val __client: HttpClient,
            private val _secretName: String,
          ) {
            public suspend operator fun invoke(selectedRepositoryIds: List<Long>): Response {
              val response = __client.put("user/codespaces/secrets/${checkedPathSegment(this._secretName.encodeURLParameter())}/repositories") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                contentType(ContentType.Application.Json)
                setBody(Body(selectedRepositoryIds = selectedRepositoryIds))
              }
              return when (response.status.value) {
                204 -> Response.NoContent
                401 -> Response.Unauthorized(response.body())
                403 -> Response.Forbidden(response.body())
                404 -> Response.NotFound(response.body())
                500 -> Response.InternalServerError(response.body())
                else -> throw ResponseException(response, "")
              }
            }

            @Serializable
            internal data class Body(
              @SerialName("selected_repository_ids")
              public val selectedRepositoryIds: List<Long>,
            )

            public sealed interface Response {
              public data object NoContent : Response

              public data class Unauthorized(
                public val `value`: BasicError,
              ) : Response

              public data class Forbidden(
                public val `value`: BasicError,
              ) : Response

              public data class NotFound(
                public val `value`: BasicError,
              ) : Response

              public data class InternalServerError(
                public val `value`: BasicError,
              ) : Response
            }
          }

          public class RepositoryIdPath internal constructor(
            private val __client: HttpClient,
            private val _secretName: String,
            private val _repositoryId: Long,
          ) {
            public val delete: Delete = Delete(__client, _secretName, _repositoryId)

            public val put: Put = Put(__client, _secretName, _repositoryId)

            public class Delete internal constructor(
              private val __client: HttpClient,
              private val _secretName: String,
              private val _repositoryId: Long,
            ) {
              public suspend operator fun invoke(): Response {
                val response = __client.delete("user/codespaces/secrets/${checkedPathSegment(this._secretName.encodeURLParameter())}/repositories/${this._repositoryId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                return when (response.status.value) {
                  204 -> Response.NoContent
                  401 -> Response.Unauthorized(response.body())
                  403 -> Response.Forbidden(response.body())
                  404 -> Response.NotFound(response.body())
                  500 -> Response.InternalServerError(response.body())
                  else -> throw ResponseException(response, "")
                }
              }

              public sealed interface Response {
                public data object NoContent : Response

                public data class Unauthorized(
                  public val `value`: BasicError,
                ) : Response

                public data class Forbidden(
                  public val `value`: BasicError,
                ) : Response

                public data class NotFound(
                  public val `value`: BasicError,
                ) : Response

                public data class InternalServerError(
                  public val `value`: BasicError,
                ) : Response
              }
            }

            public class Put internal constructor(
              private val __client: HttpClient,
              private val _secretName: String,
              private val _repositoryId: Long,
            ) {
              public suspend operator fun invoke(): Response {
                val response = __client.put("user/codespaces/secrets/${checkedPathSegment(this._secretName.encodeURLParameter())}/repositories/${this._repositoryId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                return when (response.status.value) {
                  204 -> Response.NoContent
                  401 -> Response.Unauthorized(response.body())
                  403 -> Response.Forbidden(response.body())
                  404 -> Response.NotFound(response.body())
                  500 -> Response.InternalServerError(response.body())
                  else -> throw ResponseException(response, "")
                }
              }

              public sealed interface Response {
                public data object NoContent : Response

                public data class Unauthorized(
                  public val `value`: BasicError,
                ) : Response

                public data class Forbidden(
                  public val `value`: BasicError,
                ) : Response

                public data class NotFound(
                  public val `value`: BasicError,
                ) : Response

                public data class InternalServerError(
                  public val `value`: BasicError,
                ) : Response
              }
            }
          }
        }
      }
    }

    public class CodespaceNamePath internal constructor(
      private val __client: HttpClient,
      private val _codespaceName: String,
    ) {
      public val delete: Delete = Delete(__client, _codespaceName)

      public val `get`: Get = Get(__client, _codespaceName)

      public val patch: Patch = Patch(__client, _codespaceName)

      public val exports: Exports = Exports(__client, _codespaceName)

      public val machines: Machines = Machines(__client, _codespaceName)

      public val publish: Publish = Publish(__client, _codespaceName)

      public val start: Start = Start(__client, _codespaceName)

      public val stop: Stop = Stop(__client, _codespaceName)

      public class Delete internal constructor(
        private val __client: HttpClient,
        private val _codespaceName: String,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.delete("user/codespaces/${checkedPathSegment(this._codespaceName.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            202 -> Response.Accepted(response.body())
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            500 -> Response.InternalServerError(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data class Accepted(
            public val `value`: JsonElement,
          ) : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response

          public data class InternalServerError(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _codespaceName: String,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.get("user/codespaces/${checkedPathSegment(this._codespaceName.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            200 -> Response.Ok(response.body())
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            500 -> Response.InternalServerError(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data class Ok(
            public val `value`: Codespace,
          ) : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response

          public data class InternalServerError(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Patch internal constructor(
        private val __client: HttpClient,
        private val _codespaceName: String,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.patch("user/codespaces/${checkedPathSegment(this._codespaceName.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            200 -> Response.Ok(response.body())
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public suspend operator fun invoke(
          machine: String? = null,
          displayName: String? = null,
          recentFolders: List<String>? = null,
        ): Response {
          val response = __client.patch("user/codespaces/${checkedPathSegment(this._codespaceName.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            contentType(ContentType.Application.Json)
            setBody(Body(machine = machine, displayName = displayName, recentFolders = recentFolders))
          }
          return when (response.status.value) {
            200 -> Response.Ok(response.body())
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        internal data class Body(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val machine: String? = null,
          @SerialName("display_name")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val displayName: String? = null,
          @SerialName("recent_folders")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val recentFolders: List<String>? = null,
        )

        public sealed interface Response {
          public data class Ok(
            public val `value`: Codespace,
          ) : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Exports internal constructor(
        private val __client: HttpClient,
        private val _codespaceName: String,
      ) {
        public val post: Post = Post(__client, _codespaceName)

        public fun exportId(exportId: String): ExportIdPath = ExportIdPath(__client, _codespaceName, exportId)

        public class Post internal constructor(
          private val __client: HttpClient,
          private val _codespaceName: String,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.post("user/codespaces/${checkedPathSegment(this._codespaceName.encodeURLParameter())}/exports") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              202 -> Response.Accepted(response.body())
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              404 -> Response.NotFound(response.body())
              422 -> Response.UnprocessableEntity(response.body())
              500 -> Response.InternalServerError(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            public data class Accepted(
              public val `value`: CodespaceExportDetails,
            ) : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response

            public data class UnprocessableEntity(
              public val `value`: ValidationError,
            ) : Response

            public data class InternalServerError(
              public val `value`: BasicError,
            ) : Response
          }
        }

        public class ExportIdPath internal constructor(
          private val __client: HttpClient,
          private val _codespaceName: String,
          private val _exportId: String,
        ) {
          public val `get`: Get = Get(__client, _codespaceName, _exportId)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _codespaceName: String,
            private val _exportId: String,
          ) {
            public suspend operator fun invoke(): Response {
              val response = __client.get("user/codespaces/${checkedPathSegment(this._codespaceName.encodeURLParameter())}/exports/${checkedPathSegment(this._exportId.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
              }
              return when (response.status.value) {
                200 -> Response.Ok(response.body())
                404 -> Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }

            public sealed interface Response {
              public data class Ok(
                public val `value`: CodespaceExportDetails,
              ) : Response

              public data class NotFound(
                public val `value`: BasicError,
              ) : Response
            }
          }
        }
      }

      public class Machines internal constructor(
        private val __client: HttpClient,
        private val _codespaceName: String,
      ) {
        public val `get`: Get = Get(__client, _codespaceName)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _codespaceName: String,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.get("user/codespaces/${checkedPathSegment(this._codespaceName.encodeURLParameter())}/machines") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              200 -> response.body<Response.Ok>()
              304 -> Response.NotModified
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              404 -> Response.NotFound(response.body())
              500 -> Response.InternalServerError(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            @Serializable
            public data class Ok(
              @SerialName("total_count")
              public val totalCount: Long,
              public val machines: List<CodespaceMachine>,
            ) : Response

            public data object NotModified : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response

            public data class InternalServerError(
              public val `value`: BasicError,
            ) : Response
          }
        }
      }

      public class Publish internal constructor(
        private val __client: HttpClient,
        private val _codespaceName: String,
      ) {
        public val post: Post = Post(__client, _codespaceName)

        public class Post internal constructor(
          private val __client: HttpClient,
          private val _codespaceName: String,
        ) {
          public suspend operator fun invoke(name: String? = null, `private`: Boolean? = null): Response {
            val response = __client.post("user/codespaces/${checkedPathSegment(this._codespaceName.encodeURLParameter())}/publish") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              contentType(ContentType.Application.Json)
              setBody(Body(name = name, private = private))
            }
            return when (response.status.value) {
              201 -> Response.Created(response.body())
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              404 -> Response.NotFound(response.body())
              422 -> Response.UnprocessableEntity(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          internal data class Body(
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val name: String? = null,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val `private`: Boolean? = null,
          )

          public sealed interface Response {
            public data class Created(
              public val `value`: CodespaceWithFullRepository,
            ) : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response

            public data class UnprocessableEntity(
              public val `value`: ValidationError,
            ) : Response
          }
        }
      }

      public class Start internal constructor(
        private val __client: HttpClient,
        private val _codespaceName: String,
      ) {
        public val post: Post = Post(__client, _codespaceName)

        public class Post internal constructor(
          private val __client: HttpClient,
          private val _codespaceName: String,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.post("user/codespaces/${checkedPathSegment(this._codespaceName.encodeURLParameter())}/start") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              `header`(HttpHeaders.Accept, ContentType("application", "scim+json").withParameter("q", "0.9"))
            }
            return when (response.status.value) {
              200 -> Response.Ok(response.body())
              304 -> Response.NotModified
              400 -> run {
                val ct = response.contentType()
                when {
                  ct?.match(ContentType.Application.Json) == true -> Response.JsonBadRequest(response.body())
                  ct?.match(ContentType("application", "scim+json")) == true -> Response.ScimJsonBadRequest(response.body())
                  else -> Response.JsonBadRequest(response.body())
                }
              }
              401 -> Response.Unauthorized(response.body())
              402 -> Response.PaymentRequired(response.body())
              403 -> Response.Forbidden(response.body())
              404 -> Response.NotFound(response.body())
              409 -> Response.Conflict(response.body())
              500 -> Response.InternalServerError(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            public data class Ok(
              public val `value`: Codespace,
            ) : Response

            public data object NotModified : Response

            public data class JsonBadRequest(
              public val `value`: BasicError,
            ) : Response

            public data class ScimJsonBadRequest(
              public val `value`: ScimError,
            ) : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class PaymentRequired(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response

            public data class Conflict(
              public val `value`: BasicError,
            ) : Response

            public data class InternalServerError(
              public val `value`: BasicError,
            ) : Response
          }
        }
      }

      public class Stop internal constructor(
        private val __client: HttpClient,
        private val _codespaceName: String,
      ) {
        public val post: Post = Post(__client, _codespaceName)

        public class Post internal constructor(
          private val __client: HttpClient,
          private val _codespaceName: String,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.post("user/codespaces/${checkedPathSegment(this._codespaceName.encodeURLParameter())}/stop") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              200 -> Response.Ok(response.body())
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              404 -> Response.NotFound(response.body())
              500 -> Response.InternalServerError(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            public data class Ok(
              public val `value`: Codespace,
            ) : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response

            public data class InternalServerError(
              public val `value`: BasicError,
            ) : Response
          }
        }
      }
    }
  }

  public class Docker internal constructor(
    private val __client: HttpClient,
  ) {
    public val conflicts: Conflicts = Conflicts(__client)

    public class Conflicts internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(): List<Package> {
          val response = __client.get("user/docker/conflicts") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }
    }
  }

  public class Email internal constructor(
    private val __client: HttpClient,
  ) {
    public val visibility: Visibility = Visibility(__client)

    public class Visibility internal constructor(
      private val __client: HttpClient,
    ) {
      public val patch: Patch = Patch(__client)

      public class Patch internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(visibility: Visibility): Response {
          val response = __client.patch("user/email/visibility") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            contentType(ContentType.Application.Json)
            setBody(Body(visibility = visibility))
          }
          return when (response.status.value) {
            200 -> Response.Ok(response.body())
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            422 -> Response.UnprocessableEntity(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        @Serializable
        public enum class Visibility(
          public val `value`: String,
        ) {
          @SerialName("public")
          Public("public"),
          @SerialName("private")
          Private("private"),
          ;
        }

        @Serializable
        internal data class Body(
          public val visibility: Visibility,
        )

        public sealed interface Response {
          public data class Ok(
            public val `value`: List<io.github.model.Email>,
          ) : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response

          public data class UnprocessableEntity(
            public val `value`: ValidationError,
          ) : Response
        }
      }
    }
  }

  public class Emails internal constructor(
    private val __client: HttpClient,
  ) {
    public val delete: Delete = Delete(__client)

    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Delete internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.delete("user/emails") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        return when (response.status.value) {
          204 -> Response.NoContent
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public suspend operator fun invoke(body: EmailsStrings): Response {
        val response = __client.delete("user/emails") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        return when (response.status.value) {
          204 -> Response.NoContent
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public suspend operator fun invoke(body: List<String>): Response {
        val response = __client.delete("user/emails") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        return when (response.status.value) {
          204 -> Response.NoContent
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public suspend operator fun invoke(body: String): Response {
        val response = __client.delete("user/emails") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(JsonPrimitive(body))
        }
        return when (response.status.value) {
          204 -> Response.NoContent
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      /**
       * Deletes one or more email addresses from your GitHub account. Must contain at least one email address. **Note:** Alternatively, you can pass a single email address or an `array` of emails addresses directly, but we recommend that you pass an object using the `emails` key.
       */
      @Serializable
      public data class EmailsStrings(
        public val emails: List<String>,
      )

      public sealed interface Response {
        public data object NoContent : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response

        public data class UnprocessableEntity(
          public val `value`: ValidationError,
        ) : Response
      }
    }

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/emails") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<io.github.model.Email>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.post("user/emails") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public suspend operator fun invoke(body: EmailsStrings): Response {
        val response = __client.post("user/emails") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public suspend operator fun invoke(body: List<String>): Response {
        val response = __client.post("user/emails") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public suspend operator fun invoke(body: String): Response {
        val response = __client.post("user/emails") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(JsonPrimitive(body))
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      @Serializable
      public data class EmailsStrings(
        public val emails: List<String>,
      )

      public sealed interface Response {
        public data class Created(
          public val `value`: List<io.github.model.Email>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response

        public data class UnprocessableEntity(
          public val `value`: ValidationError,
        ) : Response
      }
    }
  }

  public class Followers internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/followers") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<SimpleUser>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response
      }
    }
  }

  public class Following internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public fun username(username: String): UsernamePath = UsernamePath(__client, username)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/following") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<SimpleUser>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response
      }
    }

    public class UsernamePath internal constructor(
      private val __client: HttpClient,
      private val _username: String,
    ) {
      public val delete: Delete = Delete(__client, _username)

      public val `get`: Get = Get(__client, _username)

      public val put: Put = Put(__client, _username)

      public class Delete internal constructor(
        private val __client: HttpClient,
        private val _username: String,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.delete("user/following/${checkedPathSegment(this._username.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            204 -> Response.NoContent
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data object NoContent : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _username: String,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.get("user/following/${checkedPathSegment(this._username.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            204 -> Response.NoContent
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data object NoContent : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Put internal constructor(
        private val __client: HttpClient,
        private val _username: String,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.put("user/following/${checkedPathSegment(this._username.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            204 -> Response.NoContent
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            422 -> Response.UnprocessableEntity(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data object NoContent : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response

          public data class UnprocessableEntity(
            public val `value`: ValidationError,
          ) : Response
        }
      }
    }
  }

  public class GpgKeys internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public fun gpgKeyId(gpgKeyId: Long): GpgKeyIdPath = GpgKeyIdPath(__client, gpgKeyId)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/gpg_keys") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<GpgKey>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(name: String? = null, armoredPublicKey: String): Response {
        val response = __client.post("user/gpg_keys") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(Body(name = name, armoredPublicKey = armoredPublicKey))
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      internal data class Body(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val name: String? = null,
        @SerialName("armored_public_key")
        public val armoredPublicKey: String,
      )

      public sealed interface Response {
        public data class Created(
          public val `value`: GpgKey,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response

        public data class UnprocessableEntity(
          public val `value`: ValidationError,
        ) : Response
      }
    }

    public class GpgKeyIdPath internal constructor(
      private val __client: HttpClient,
      private val _gpgKeyId: Long,
    ) {
      public val delete: Delete = Delete(__client, _gpgKeyId)

      public val `get`: Get = Get(__client, _gpgKeyId)

      public class Delete internal constructor(
        private val __client: HttpClient,
        private val _gpgKeyId: Long,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.delete("user/gpg_keys/${this._gpgKeyId}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            204 -> Response.NoContent
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            422 -> Response.UnprocessableEntity(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data object NoContent : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response

          public data class UnprocessableEntity(
            public val `value`: ValidationError,
          ) : Response
        }
      }

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _gpgKeyId: Long,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.get("user/gpg_keys/${this._gpgKeyId}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            200 -> Response.Ok(response.body())
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data class Ok(
            public val `value`: GpgKey,
          ) : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response
        }
      }
    }
  }

  public class Installations internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public fun installationId(installationId: Long): InstallationIdPath = InstallationIdPath(__client, installationId)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/installations") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> response.body<Response.Ok>()
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        @Serializable
        public data class Ok(
          @SerialName("total_count")
          public val totalCount: Long,
          public val installations: List<Installation>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response
      }
    }

    public class InstallationIdPath internal constructor(
      private val __client: HttpClient,
      private val _installationId: Long,
    ) {
      public val repositories: Repositories = Repositories(__client, _installationId)

      public class Repositories internal constructor(
        private val __client: HttpClient,
        private val _installationId: Long,
      ) {
        public val `get`: Get = Get(__client, _installationId)

        public fun repositoryId(repositoryId: Long): RepositoryIdPath = RepositoryIdPath(__client, _installationId, repositoryId)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _installationId: Long,
        ) {
          public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
            val response = __client.get("user/installations/${this._installationId}/repositories") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (perPage != null) {
                this.url.encodedParameters.append("per_page", perPage.toString())
              }
              if (page != null) {
                this.url.encodedParameters.append("page", page.toString())
              }
            }
            return when (response.status.value) {
              200 -> response.body<Response.Ok>()
              304 -> Response.NotModified
              403 -> Response.Forbidden(response.body())
              404 -> Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            @OptIn(ExperimentalSerializationApi::class)
            @Serializable
            public data class Ok(
              @SerialName("total_count")
              public val totalCount: Long,
              @SerialName("repository_selection")
              @EncodeDefault(EncodeDefault.Mode.NEVER)
              public val repositorySelection: String? = null,
              public val repositories: List<Repository>,
            ) : Response

            public data object NotModified : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response
          }
        }

        public class RepositoryIdPath internal constructor(
          private val __client: HttpClient,
          private val _installationId: Long,
          private val _repositoryId: Long,
        ) {
          public val delete: Delete = Delete(__client, _installationId, _repositoryId)

          public val put: Put = Put(__client, _installationId, _repositoryId)

          public class Delete internal constructor(
            private val __client: HttpClient,
            private val _installationId: Long,
            private val _repositoryId: Long,
          ) {
            public suspend operator fun invoke(): Response {
              val response = __client.delete("user/installations/${this._installationId}/repositories/${this._repositoryId}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
              }
              return when (response.status.value) {
                204 -> Response.NoContent
                304 -> Response.NotModified
                403 -> Response.Forbidden(response.body())
                404 -> Response.NotFound(response.body())
                422 -> Response.UnprocessableEntity
                else -> throw ResponseException(response, "")
              }
            }

            public sealed interface Response {
              public data object NoContent : Response

              public data object NotModified : Response

              public data class Forbidden(
                public val `value`: BasicError,
              ) : Response

              public data class NotFound(
                public val `value`: BasicError,
              ) : Response

              public data object UnprocessableEntity : Response
            }
          }

          public class Put internal constructor(
            private val __client: HttpClient,
            private val _installationId: Long,
            private val _repositoryId: Long,
          ) {
            public suspend operator fun invoke(): Response {
              val response = __client.put("user/installations/${this._installationId}/repositories/${this._repositoryId}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
              }
              return when (response.status.value) {
                204 -> Response.NoContent
                304 -> Response.NotModified
                403 -> Response.Forbidden(response.body())
                404 -> Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }

            public sealed interface Response {
              public data object NoContent : Response

              public data object NotModified : Response

              public data class Forbidden(
                public val `value`: BasicError,
              ) : Response

              public data class NotFound(
                public val `value`: BasicError,
              ) : Response
            }
          }
        }
      }
    }
  }

  public class InteractionLimits internal constructor(
    private val __client: HttpClient,
  ) {
    public val delete: Delete = Delete(__client)

    public val `get`: Get = Get(__client)

    public val put: Put = Put(__client)

    public class Delete internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke() {
        val response = __client.delete("user/interaction-limits")
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("user/interaction-limits") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        return when (response.status.value) {
          200 -> response.body<Response.Ok>()
          204 -> Response.NoContent
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        @Serializable(with = Ok.Serializer::class)
        public sealed interface Ok : Response {
          @Serializable
          @JvmInline
          public value class CaseInteractionLimitResponse(
            public val `value`: InteractionLimitResponse,
          ) : Ok

          @Serializable
          public data object Empty : Ok

          public object Serializer : KSerializer<Ok> {
            @OptIn(
              InternalSerializationApi::class,
              ExperimentalSerializationApi::class,
            )
            override val descriptor: SerialDescriptor =
                buildSerialDescriptor("io.github.api.User.InteractionLimits.Get.Response.Ok", PolymorphicKind.SEALED) {
              element("CaseInteractionLimitResponse", InteractionLimitResponse.serializer().descriptor)
              element("Empty", Empty.serializer().descriptor)
            }

            override fun deserialize(decoder: Decoder): Ok {
              val value = decoder.decodeSerializableValue(JsonElement.serializer())
              val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
              return when {
                value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
                "limit" in value -> when {
                  admitsInteractionLimitResponse(value, json, true) -> CaseInteractionLimitResponse(json.decodeCase("User.InteractionLimits.Get.Response.Ok", "CaseInteractionLimitResponse", InteractionLimitResponse.serializer(), value))
                  admitsUnit(value, json) -> json.decodeCase("User.InteractionLimits.Get.Response.Ok", "Empty", Empty.serializer(), value)
                  admitsInteractionLimitResponse(value, json, false) -> CaseInteractionLimitResponse(json.decodeCase("User.InteractionLimits.Get.Response.Ok", "CaseInteractionLimitResponse", InteractionLimitResponse.serializer(), value))
                  admitsUnit(value, json) -> json.decodeCase("User.InteractionLimits.Get.Response.Ok", "Empty", Empty.serializer(), value)
                  else -> CaseInteractionLimitResponse(json.decodeCase("User.InteractionLimits.Get.Response.Ok", "CaseInteractionLimitResponse", InteractionLimitResponse.serializer(), value))
                }
                else -> when {
                  admitsUnit(value, json) -> json.decodeCase("User.InteractionLimits.Get.Response.Ok", "Empty", Empty.serializer(), value)
                  admitsInteractionLimitResponse(value, json, true) -> CaseInteractionLimitResponse(json.decodeCase("User.InteractionLimits.Get.Response.Ok", "CaseInteractionLimitResponse", InteractionLimitResponse.serializer(), value))
                  admitsUnit(value, json) -> json.decodeCase("User.InteractionLimits.Get.Response.Ok", "Empty", Empty.serializer(), value)
                  admitsInteractionLimitResponse(value, json, false) -> CaseInteractionLimitResponse(json.decodeCase("User.InteractionLimits.Get.Response.Ok", "CaseInteractionLimitResponse", InteractionLimitResponse.serializer(), value))
                  else -> json.decodeCase("User.InteractionLimits.Get.Response.Ok", "Empty", Empty.serializer(), value)
                }
              }
            }

            override fun serialize(encoder: Encoder, `value`: Ok) {
              when(value) {
                is CaseInteractionLimitResponse -> encoder.encodeSerializableValue(InteractionLimitResponse.serializer(), value.value)
                is Empty -> encoder.encodeSerializableValue(Empty.serializer(), value)
              }
            }
          }
        }

        public data object NoContent : Response
      }
    }

    public class Put internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(body: InteractionLimit): Response {
        val response = __client.put("user/interaction-limits") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: InteractionLimitResponse,
        ) : Response

        public data class UnprocessableEntity(
          public val `value`: ValidationError,
        ) : Response
      }
    }
  }

  public class Issues internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        filter: Filter? = null,
        state: State? = null,
        labels: String? = null,
        sort: Sort? = null,
        direction: Direction? = null,
        since: Instant? = null,
        perPage: Long? = null,
        page: Long? = null,
      ): Response {
        val response = __client.get("user/issues") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (filter != null) {
            this.url.encodedParameters.append("filter", filter.value.encodeURLParameter())
          }
          if (state != null) {
            this.url.encodedParameters.append("state", state.value.encodeURLParameter())
          }
          if (labels != null) {
            this.url.encodedParameters.append("labels", labels.encodeURLParameter())
          }
          if (sort != null) {
            this.url.encodedParameters.append("sort", sort.value.encodeURLParameter())
          }
          if (direction != null) {
            this.url.encodedParameters.append("direction", direction.value.encodeURLParameter())
          }
          if (since != null) {
            this.url.encodedParameters.append("since", since.toString().encodeURLParameter())
          }
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      @Serializable
      public enum class Filter(
        public val `value`: String,
      ) {
        @SerialName("assigned")
        Assigned("assigned"),
        @SerialName("created")
        Created("created"),
        @SerialName("mentioned")
        Mentioned("mentioned"),
        @SerialName("subscribed")
        Subscribed("subscribed"),
        @SerialName("repos")
        Repos("repos"),
        @SerialName("all")
        All("all"),
        ;
      }

      @Serializable
      public enum class State(
        public val `value`: String,
      ) {
        @SerialName("open")
        Open("open"),
        @SerialName("closed")
        Closed("closed"),
        @SerialName("all")
        All("all"),
        ;
      }

      @Serializable
      public enum class Sort(
        public val `value`: String,
      ) {
        @SerialName("created")
        Created("created"),
        @SerialName("updated")
        Updated("updated"),
        @SerialName("comments")
        Comments("comments"),
        ;
      }

      @Serializable
      public enum class Direction(
        public val `value`: String,
      ) {
        @SerialName("asc")
        Asc("asc"),
        @SerialName("desc")
        Desc("desc"),
        ;
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<Issue>,
        ) : Response

        public data object NotModified : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }
  }

  public class Keys internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public fun keyId(keyId: Long): KeyIdPath = KeyIdPath(__client, keyId)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/keys") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<Key>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(title: String? = null, key: String): Response {
        val response = __client.post("user/keys") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(Body(title = title, key = key))
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      internal data class Body(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val title: String? = null,
        public val key: String,
      )

      public sealed interface Response {
        public data class Created(
          public val `value`: Key,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response

        public data class UnprocessableEntity(
          public val `value`: ValidationError,
        ) : Response
      }
    }

    public class KeyIdPath internal constructor(
      private val __client: HttpClient,
      private val _keyId: Long,
    ) {
      public val delete: Delete = Delete(__client, _keyId)

      public val `get`: Get = Get(__client, _keyId)

      public class Delete internal constructor(
        private val __client: HttpClient,
        private val _keyId: Long,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.delete("user/keys/${this._keyId}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            204 -> Response.NoContent
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data object NoContent : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _keyId: Long,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.get("user/keys/${this._keyId}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            200 -> Response.Ok(response.body())
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data class Ok(
            public val `value`: Key,
          ) : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response
        }
      }
    }
  }

  public class MarketplacePurchases internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val stubbed: Stubbed = Stubbed(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/marketplace_purchases") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<UserMarketplacePurchase>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }

    public class Stubbed internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
          val response = __client.get("user/marketplace_purchases/stubbed") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (perPage != null) {
              this.url.encodedParameters.append("per_page", perPage.toString())
            }
            if (page != null) {
              this.url.encodedParameters.append("page", page.toString())
            }
          }
          return when (response.status.value) {
            200 -> Response.Ok(response.body())
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data class Ok(
            public val `value`: List<UserMarketplacePurchase>,
          ) : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response
        }
      }
    }
  }

  public class Memberships internal constructor(
    private val __client: HttpClient,
  ) {
    public val orgs: Orgs = Orgs(__client)

    public class Orgs internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public fun org(org: String): OrgPath = OrgPath(__client, org)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(
          state: State? = null,
          perPage: Long? = null,
          page: Long? = null,
        ): Response {
          val response = __client.get("user/memberships/orgs") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (state != null) {
              this.url.encodedParameters.append("state", state.value.encodeURLParameter())
            }
            if (perPage != null) {
              this.url.encodedParameters.append("per_page", perPage.toString())
            }
            if (page != null) {
              this.url.encodedParameters.append("page", page.toString())
            }
          }
          return when (response.status.value) {
            200 -> Response.Ok(response.body())
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            422 -> Response.UnprocessableEntity(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        @Serializable
        public enum class State(
          public val `value`: String,
        ) {
          @SerialName("active")
          Active("active"),
          @SerialName("pending")
          Pending("pending"),
          ;
        }

        public sealed interface Response {
          public data class Ok(
            public val `value`: List<OrgMembership>,
          ) : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class UnprocessableEntity(
            public val `value`: ValidationError,
          ) : Response
        }
      }

      public class OrgPath internal constructor(
        private val __client: HttpClient,
        private val _org: String,
      ) {
        public val `get`: Get = Get(__client, _org)

        public val patch: Patch = Patch(__client, _org)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _org: String,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.get("user/memberships/orgs/${checkedPathSegment(this._org.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              200 -> Response.Ok(response.body())
              403 -> Response.Forbidden(response.body())
              404 -> Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            public data class Ok(
              public val `value`: OrgMembership,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response
          }
        }

        public class Patch internal constructor(
          private val __client: HttpClient,
          private val _org: String,
        ) {
          public suspend operator fun invoke(state: State): Response {
            val response = __client.patch("user/memberships/orgs/${checkedPathSegment(this._org.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              contentType(ContentType.Application.Json)
              setBody(Body(state = state))
            }
            return when (response.status.value) {
              200 -> Response.Ok(response.body())
              403 -> Response.Forbidden(response.body())
              404 -> Response.NotFound(response.body())
              422 -> Response.UnprocessableEntity(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          @Serializable
          public enum class State(
            public val `value`: String,
          ) {
            @SerialName("active")
            Active("active"),
            ;
          }

          @Serializable
          internal data class Body(
            public val state: State,
          )

          public sealed interface Response {
            public data class Ok(
              public val `value`: OrgMembership,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response

            public data class UnprocessableEntity(
              public val `value`: ValidationError,
            ) : Response
          }
        }
      }
    }
  }

  public class Migrations internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public fun migrationId(migrationId: Long): MigrationIdPath = MigrationIdPath(__client, migrationId)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/migrations") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<Migration>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        lockRepositories: Boolean? = null,
        excludeMetadata: Boolean? = null,
        excludeGitData: Boolean? = null,
        excludeAttachments: Boolean? = null,
        excludeReleases: Boolean? = null,
        excludeOwnerProjects: Boolean? = null,
        orgMetadataOnly: Boolean? = null,
        exclude: List<Exclude>? = null,
        repositories: List<String>,
      ): Response {
        val response = __client.post("user/migrations") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(Body(lockRepositories = lockRepositories, excludeMetadata = excludeMetadata, excludeGitData = excludeGitData, excludeAttachments = excludeAttachments, excludeReleases = excludeReleases, excludeOwnerProjects = excludeOwnerProjects, orgMetadataOnly = orgMetadataOnly, exclude = exclude, repositories = repositories))
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      @Serializable
      public enum class Exclude(
        public val `value`: String,
      ) {
        @SerialName("repositories")
        Repositories("repositories"),
        ;
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      internal data class Body(
        @SerialName("lock_repositories")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val lockRepositories: Boolean? = null,
        @SerialName("exclude_metadata")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val excludeMetadata: Boolean? = null,
        @SerialName("exclude_git_data")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val excludeGitData: Boolean? = null,
        @SerialName("exclude_attachments")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val excludeAttachments: Boolean? = null,
        @SerialName("exclude_releases")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val excludeReleases: Boolean? = null,
        @SerialName("exclude_owner_projects")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val excludeOwnerProjects: Boolean? = null,
        @SerialName("org_metadata_only")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val orgMetadataOnly: Boolean? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val exclude: List<Exclude>? = null,
        public val repositories: List<String>,
      )

      public sealed interface Response {
        public data class Created(
          public val `value`: Migration,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class UnprocessableEntity(
          public val `value`: ValidationError,
        ) : Response
      }
    }

    public class MigrationIdPath internal constructor(
      private val __client: HttpClient,
      private val _migrationId: Long,
    ) {
      public val `get`: Get = Get(__client, _migrationId)

      public val archive: Archive = Archive(__client, _migrationId)

      public val repos: Repos = Repos(__client, _migrationId)

      public val repositories: Repositories = Repositories(__client, _migrationId)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _migrationId: Long,
      ) {
        public suspend operator fun invoke(exclude: List<String>? = null): Response {
          val response = __client.get("user/migrations/${this._migrationId}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            exclude?.forEach { this.url.encodedParameters.append("exclude", it.encodeURLParameter()) }
          }
          return when (response.status.value) {
            200 -> Response.Ok(response.body())
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data class Ok(
            public val `value`: Migration,
          ) : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Archive internal constructor(
        private val __client: HttpClient,
        private val _migrationId: Long,
      ) {
        public val delete: Delete = Delete(__client, _migrationId)

        public val `get`: Get = Get(__client, _migrationId)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _migrationId: Long,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.delete("user/migrations/${this._migrationId}/archive") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              204 -> Response.NoContent
              304 -> Response.NotModified
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              404 -> Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            public data object NoContent : Response

            public data object NotModified : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _migrationId: Long,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.get("user/migrations/${this._migrationId}/archive") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              302 -> Response.Found
              304 -> Response.NotModified
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            public data object Found : Response

            public data object NotModified : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response
          }
        }
      }

      public class Repos internal constructor(
        private val __client: HttpClient,
        private val _migrationId: Long,
      ) {
        public fun repoName(repoName: String): RepoNamePath = RepoNamePath(__client, _migrationId, repoName)

        public class RepoNamePath internal constructor(
          private val __client: HttpClient,
          private val _migrationId: Long,
          private val _repoName: String,
        ) {
          public val lock: Lock = Lock(__client, _migrationId, _repoName)

          public class Lock internal constructor(
            private val __client: HttpClient,
            private val _migrationId: Long,
            private val _repoName: String,
          ) {
            public val delete: Delete = Delete(__client, _migrationId, _repoName)

            public class Delete internal constructor(
              private val __client: HttpClient,
              private val _migrationId: Long,
              private val _repoName: String,
            ) {
              public suspend operator fun invoke(): Response {
                val response = __client.delete("user/migrations/${this._migrationId}/repos/${checkedPathSegment(this._repoName.encodeURLParameter())}/lock") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                return when (response.status.value) {
                  204 -> Response.NoContent
                  304 -> Response.NotModified
                  401 -> Response.Unauthorized(response.body())
                  403 -> Response.Forbidden(response.body())
                  404 -> Response.NotFound(response.body())
                  else -> throw ResponseException(response, "")
                }
              }

              public sealed interface Response {
                public data object NoContent : Response

                public data object NotModified : Response

                public data class Unauthorized(
                  public val `value`: BasicError,
                ) : Response

                public data class Forbidden(
                  public val `value`: BasicError,
                ) : Response

                public data class NotFound(
                  public val `value`: BasicError,
                ) : Response
              }
            }
          }
        }
      }

      public class Repositories internal constructor(
        private val __client: HttpClient,
        private val _migrationId: Long,
      ) {
        public val `get`: Get = Get(__client, _migrationId)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _migrationId: Long,
        ) {
          public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
            val response = __client.get("user/migrations/${this._migrationId}/repositories") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (perPage != null) {
                this.url.encodedParameters.append("per_page", perPage.toString())
              }
              if (page != null) {
                this.url.encodedParameters.append("page", page.toString())
              }
            }
            return when (response.status.value) {
              200 -> Response.Ok(response.body())
              404 -> Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            public data class Ok(
              public val `value`: List<MinimalRepository>,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response
          }
        }
      }
    }
  }

  public class Orgs internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/orgs") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<OrganizationSimple>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response
      }
    }
  }

  public class Packages internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val npm: Npm = Npm(__client)

    public val maven: Maven = Maven(__client)

    public val rubygems: Rubygems = Rubygems(__client)

    public val docker: Docker = Docker(__client)

    public val nuget: Nuget = Nuget(__client)

    public val container: Container = Container(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        packageType: PackageType,
        visibility: Visibility? = null,
        page: Long? = null,
        perPage: Long? = null,
      ): Response {
        val response = __client.get("user/packages") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          this.url.encodedParameters.append("package_type", packageType.value.encodeURLParameter())
          if (visibility != null) {
            this.url.encodedParameters.append("visibility", visibility.value.encodeURLParameter())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          400 -> Response.BadRequest
          else -> throw ResponseException(response, "")
        }
      }

      @Serializable
      public enum class PackageType(
        public val `value`: String,
      ) {
        @SerialName("npm")
        Npm("npm"),
        @SerialName("maven")
        Maven("maven"),
        @SerialName("rubygems")
        Rubygems("rubygems"),
        @SerialName("docker")
        Docker("docker"),
        @SerialName("nuget")
        Nuget("nuget"),
        @SerialName("container")
        Container("container"),
        ;
      }

      @Serializable
      public enum class Visibility(
        public val `value`: String,
      ) {
        @SerialName("public")
        Public("public"),
        @SerialName("private")
        Private("private"),
        @SerialName("internal")
        Internal("internal"),
        ;
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<Package>,
        ) : Response

        public data object BadRequest : Response
      }
    }

    public class Npm internal constructor(
      private val __client: HttpClient,
    ) {
      public fun packageName(packageName: String): PackageNamePath = PackageNamePath(__client, packageName)

      public class PackageNamePath internal constructor(
        private val __client: HttpClient,
        private val _packageName: String,
      ) {
        public val delete: Delete = Delete(__client, _packageName)

        public val `get`: Get = Get(__client, _packageName)

        public val restore: Restore = Restore(__client, _packageName)

        public val versions: Versions = Versions(__client, _packageName)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public suspend operator fun invoke(): PackageType.PackageNamePath.Delete.Response {
            val response = __client.delete("user/packages/npm/${checkedPathSegment(this._packageName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              204 -> PackageType.PackageNamePath.Delete.Response.NoContent
              401 -> PackageType.PackageNamePath.Delete.Response.Unauthorized(response.body())
              403 -> PackageType.PackageNamePath.Delete.Response.Forbidden(response.body())
              404 -> PackageType.PackageNamePath.Delete.Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public suspend operator fun invoke(): Package {
            val response = __client.get("user/packages/npm/${checkedPathSegment(this._packageName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Restore internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public val post: Post = Post(__client, _packageName)

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
          ) {
            public suspend operator fun invoke(token: String? = null): PackageType.PackageNamePath.Restore.Post.Response {
              val response = __client.post("user/packages/npm/${checkedPathSegment(this._packageName.encodeURLParameter())}/restore") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (token != null) {
                  this.url.encodedParameters.append("token", token.encodeURLParameter())
                }
              }
              return when (response.status.value) {
                204 -> PackageType.PackageNamePath.Restore.Post.Response.NoContent
                401 -> PackageType.PackageNamePath.Restore.Post.Response.Unauthorized(response.body())
                403 -> PackageType.PackageNamePath.Restore.Post.Response.Forbidden(response.body())
                404 -> PackageType.PackageNamePath.Restore.Post.Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }
          }
        }

        public class Versions internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public val `get`: Get = Get(__client, _packageName)

          public fun packageVersionId(packageVersionId: Long): PackageVersionIdPath = PackageVersionIdPath(__client, _packageName, packageVersionId)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
          ) {
            public suspend operator fun invoke(
              page: Long? = null,
              perPage: Long? = null,
              state: PackageType.PackageNamePath.Versions.Get.State? = null,
            ): PackageType.PackageNamePath.Versions.Get.Response {
              val response = __client.get("user/packages/npm/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (page != null) {
                  this.url.encodedParameters.append("page", page.toString())
                }
                if (perPage != null) {
                  this.url.encodedParameters.append("per_page", perPage.toString())
                }
                if (state != null) {
                  this.url.encodedParameters.append("state", state.value.encodeURLParameter())
                }
              }
              return when (response.status.value) {
                200 -> PackageType.PackageNamePath.Versions.Get.Response.Ok(response.body())
                401 -> PackageType.PackageNamePath.Versions.Get.Response.Unauthorized(response.body())
                403 -> PackageType.PackageNamePath.Versions.Get.Response.Forbidden(response.body())
                404 -> PackageType.PackageNamePath.Versions.Get.Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }
          }

          public class PackageVersionIdPath internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
            private val _packageVersionId: Long,
          ) {
            public val delete: Delete = Delete(__client, _packageName, _packageVersionId)

            public val `get`: Get = Get(__client, _packageName, _packageVersionId)

            public val restore: Restore = Restore(__client, _packageName, _packageVersionId)

            public class Delete internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public suspend operator fun invoke(): PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response {
                val response = __client.delete("user/packages/npm/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                return when (response.status.value) {
                  204 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.NoContent
                  401 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.Unauthorized(response.body())
                  403 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.Forbidden(response.body())
                  404 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.NotFound(response.body())
                  else -> throw ResponseException(response, "")
                }
              }
            }

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public suspend operator fun invoke(): PackageVersion {
                val response = __client.get("user/packages/npm/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Restore internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public val post: Post = Post(__client, _packageName, _packageVersionId)

              public class Post internal constructor(
                private val __client: HttpClient,
                private val _packageName: String,
                private val _packageVersionId: Long,
              ) {
                public suspend operator fun invoke(): PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response {
                  val response = __client.post("user/packages/npm/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}/restore") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  }
                  return when (response.status.value) {
                    204 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.NoContent
                    401 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.Unauthorized(response.body())
                    403 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.Forbidden(response.body())
                    404 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.NotFound(response.body())
                    else -> throw ResponseException(response, "")
                  }
                }
              }
            }
          }
        }
      }
    }

    public class Maven internal constructor(
      private val __client: HttpClient,
    ) {
      public fun packageName(packageName: String): PackageNamePath = PackageNamePath(__client, packageName)

      public class PackageNamePath internal constructor(
        private val __client: HttpClient,
        private val _packageName: String,
      ) {
        public val delete: Delete = Delete(__client, _packageName)

        public val `get`: Get = Get(__client, _packageName)

        public val restore: Restore = Restore(__client, _packageName)

        public val versions: Versions = Versions(__client, _packageName)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public suspend operator fun invoke(): PackageType.PackageNamePath.Delete.Response {
            val response = __client.delete("user/packages/maven/${checkedPathSegment(this._packageName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              204 -> PackageType.PackageNamePath.Delete.Response.NoContent
              401 -> PackageType.PackageNamePath.Delete.Response.Unauthorized(response.body())
              403 -> PackageType.PackageNamePath.Delete.Response.Forbidden(response.body())
              404 -> PackageType.PackageNamePath.Delete.Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public suspend operator fun invoke(): Package {
            val response = __client.get("user/packages/maven/${checkedPathSegment(this._packageName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Restore internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public val post: Post = Post(__client, _packageName)

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
          ) {
            public suspend operator fun invoke(token: String? = null): PackageType.PackageNamePath.Restore.Post.Response {
              val response = __client.post("user/packages/maven/${checkedPathSegment(this._packageName.encodeURLParameter())}/restore") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (token != null) {
                  this.url.encodedParameters.append("token", token.encodeURLParameter())
                }
              }
              return when (response.status.value) {
                204 -> PackageType.PackageNamePath.Restore.Post.Response.NoContent
                401 -> PackageType.PackageNamePath.Restore.Post.Response.Unauthorized(response.body())
                403 -> PackageType.PackageNamePath.Restore.Post.Response.Forbidden(response.body())
                404 -> PackageType.PackageNamePath.Restore.Post.Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }
          }
        }

        public class Versions internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public val `get`: Get = Get(__client, _packageName)

          public fun packageVersionId(packageVersionId: Long): PackageVersionIdPath = PackageVersionIdPath(__client, _packageName, packageVersionId)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
          ) {
            public suspend operator fun invoke(
              page: Long? = null,
              perPage: Long? = null,
              state: PackageType.PackageNamePath.Versions.Get.State? = null,
            ): PackageType.PackageNamePath.Versions.Get.Response {
              val response = __client.get("user/packages/maven/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (page != null) {
                  this.url.encodedParameters.append("page", page.toString())
                }
                if (perPage != null) {
                  this.url.encodedParameters.append("per_page", perPage.toString())
                }
                if (state != null) {
                  this.url.encodedParameters.append("state", state.value.encodeURLParameter())
                }
              }
              return when (response.status.value) {
                200 -> PackageType.PackageNamePath.Versions.Get.Response.Ok(response.body())
                401 -> PackageType.PackageNamePath.Versions.Get.Response.Unauthorized(response.body())
                403 -> PackageType.PackageNamePath.Versions.Get.Response.Forbidden(response.body())
                404 -> PackageType.PackageNamePath.Versions.Get.Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }
          }

          public class PackageVersionIdPath internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
            private val _packageVersionId: Long,
          ) {
            public val delete: Delete = Delete(__client, _packageName, _packageVersionId)

            public val `get`: Get = Get(__client, _packageName, _packageVersionId)

            public val restore: Restore = Restore(__client, _packageName, _packageVersionId)

            public class Delete internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public suspend operator fun invoke(): PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response {
                val response = __client.delete("user/packages/maven/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                return when (response.status.value) {
                  204 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.NoContent
                  401 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.Unauthorized(response.body())
                  403 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.Forbidden(response.body())
                  404 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.NotFound(response.body())
                  else -> throw ResponseException(response, "")
                }
              }
            }

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public suspend operator fun invoke(): PackageVersion {
                val response = __client.get("user/packages/maven/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Restore internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public val post: Post = Post(__client, _packageName, _packageVersionId)

              public class Post internal constructor(
                private val __client: HttpClient,
                private val _packageName: String,
                private val _packageVersionId: Long,
              ) {
                public suspend operator fun invoke(): PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response {
                  val response = __client.post("user/packages/maven/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}/restore") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  }
                  return when (response.status.value) {
                    204 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.NoContent
                    401 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.Unauthorized(response.body())
                    403 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.Forbidden(response.body())
                    404 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.NotFound(response.body())
                    else -> throw ResponseException(response, "")
                  }
                }
              }
            }
          }
        }
      }
    }

    public class Rubygems internal constructor(
      private val __client: HttpClient,
    ) {
      public fun packageName(packageName: String): PackageNamePath = PackageNamePath(__client, packageName)

      public class PackageNamePath internal constructor(
        private val __client: HttpClient,
        private val _packageName: String,
      ) {
        public val delete: Delete = Delete(__client, _packageName)

        public val `get`: Get = Get(__client, _packageName)

        public val restore: Restore = Restore(__client, _packageName)

        public val versions: Versions = Versions(__client, _packageName)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public suspend operator fun invoke(): PackageType.PackageNamePath.Delete.Response {
            val response = __client.delete("user/packages/rubygems/${checkedPathSegment(this._packageName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              204 -> PackageType.PackageNamePath.Delete.Response.NoContent
              401 -> PackageType.PackageNamePath.Delete.Response.Unauthorized(response.body())
              403 -> PackageType.PackageNamePath.Delete.Response.Forbidden(response.body())
              404 -> PackageType.PackageNamePath.Delete.Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public suspend operator fun invoke(): Package {
            val response = __client.get("user/packages/rubygems/${checkedPathSegment(this._packageName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Restore internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public val post: Post = Post(__client, _packageName)

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
          ) {
            public suspend operator fun invoke(token: String? = null): PackageType.PackageNamePath.Restore.Post.Response {
              val response = __client.post("user/packages/rubygems/${checkedPathSegment(this._packageName.encodeURLParameter())}/restore") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (token != null) {
                  this.url.encodedParameters.append("token", token.encodeURLParameter())
                }
              }
              return when (response.status.value) {
                204 -> PackageType.PackageNamePath.Restore.Post.Response.NoContent
                401 -> PackageType.PackageNamePath.Restore.Post.Response.Unauthorized(response.body())
                403 -> PackageType.PackageNamePath.Restore.Post.Response.Forbidden(response.body())
                404 -> PackageType.PackageNamePath.Restore.Post.Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }
          }
        }

        public class Versions internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public val `get`: Get = Get(__client, _packageName)

          public fun packageVersionId(packageVersionId: Long): PackageVersionIdPath = PackageVersionIdPath(__client, _packageName, packageVersionId)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
          ) {
            public suspend operator fun invoke(
              page: Long? = null,
              perPage: Long? = null,
              state: PackageType.PackageNamePath.Versions.Get.State? = null,
            ): PackageType.PackageNamePath.Versions.Get.Response {
              val response = __client.get("user/packages/rubygems/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (page != null) {
                  this.url.encodedParameters.append("page", page.toString())
                }
                if (perPage != null) {
                  this.url.encodedParameters.append("per_page", perPage.toString())
                }
                if (state != null) {
                  this.url.encodedParameters.append("state", state.value.encodeURLParameter())
                }
              }
              return when (response.status.value) {
                200 -> PackageType.PackageNamePath.Versions.Get.Response.Ok(response.body())
                401 -> PackageType.PackageNamePath.Versions.Get.Response.Unauthorized(response.body())
                403 -> PackageType.PackageNamePath.Versions.Get.Response.Forbidden(response.body())
                404 -> PackageType.PackageNamePath.Versions.Get.Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }
          }

          public class PackageVersionIdPath internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
            private val _packageVersionId: Long,
          ) {
            public val delete: Delete = Delete(__client, _packageName, _packageVersionId)

            public val `get`: Get = Get(__client, _packageName, _packageVersionId)

            public val restore: Restore = Restore(__client, _packageName, _packageVersionId)

            public class Delete internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public suspend operator fun invoke(): PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response {
                val response = __client.delete("user/packages/rubygems/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                return when (response.status.value) {
                  204 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.NoContent
                  401 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.Unauthorized(response.body())
                  403 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.Forbidden(response.body())
                  404 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.NotFound(response.body())
                  else -> throw ResponseException(response, "")
                }
              }
            }

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public suspend operator fun invoke(): PackageVersion {
                val response = __client.get("user/packages/rubygems/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Restore internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public val post: Post = Post(__client, _packageName, _packageVersionId)

              public class Post internal constructor(
                private val __client: HttpClient,
                private val _packageName: String,
                private val _packageVersionId: Long,
              ) {
                public suspend operator fun invoke(): PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response {
                  val response = __client.post("user/packages/rubygems/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}/restore") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  }
                  return when (response.status.value) {
                    204 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.NoContent
                    401 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.Unauthorized(response.body())
                    403 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.Forbidden(response.body())
                    404 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.NotFound(response.body())
                    else -> throw ResponseException(response, "")
                  }
                }
              }
            }
          }
        }
      }
    }

    public class Docker internal constructor(
      private val __client: HttpClient,
    ) {
      public fun packageName(packageName: String): PackageNamePath = PackageNamePath(__client, packageName)

      public class PackageNamePath internal constructor(
        private val __client: HttpClient,
        private val _packageName: String,
      ) {
        public val delete: Delete = Delete(__client, _packageName)

        public val `get`: Get = Get(__client, _packageName)

        public val restore: Restore = Restore(__client, _packageName)

        public val versions: Versions = Versions(__client, _packageName)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public suspend operator fun invoke(): PackageType.PackageNamePath.Delete.Response {
            val response = __client.delete("user/packages/docker/${checkedPathSegment(this._packageName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              204 -> PackageType.PackageNamePath.Delete.Response.NoContent
              401 -> PackageType.PackageNamePath.Delete.Response.Unauthorized(response.body())
              403 -> PackageType.PackageNamePath.Delete.Response.Forbidden(response.body())
              404 -> PackageType.PackageNamePath.Delete.Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public suspend operator fun invoke(): Package {
            val response = __client.get("user/packages/docker/${checkedPathSegment(this._packageName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Restore internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public val post: Post = Post(__client, _packageName)

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
          ) {
            public suspend operator fun invoke(token: String? = null): PackageType.PackageNamePath.Restore.Post.Response {
              val response = __client.post("user/packages/docker/${checkedPathSegment(this._packageName.encodeURLParameter())}/restore") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (token != null) {
                  this.url.encodedParameters.append("token", token.encodeURLParameter())
                }
              }
              return when (response.status.value) {
                204 -> PackageType.PackageNamePath.Restore.Post.Response.NoContent
                401 -> PackageType.PackageNamePath.Restore.Post.Response.Unauthorized(response.body())
                403 -> PackageType.PackageNamePath.Restore.Post.Response.Forbidden(response.body())
                404 -> PackageType.PackageNamePath.Restore.Post.Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }
          }
        }

        public class Versions internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public val `get`: Get = Get(__client, _packageName)

          public fun packageVersionId(packageVersionId: Long): PackageVersionIdPath = PackageVersionIdPath(__client, _packageName, packageVersionId)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
          ) {
            public suspend operator fun invoke(
              page: Long? = null,
              perPage: Long? = null,
              state: PackageType.PackageNamePath.Versions.Get.State? = null,
            ): PackageType.PackageNamePath.Versions.Get.Response {
              val response = __client.get("user/packages/docker/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (page != null) {
                  this.url.encodedParameters.append("page", page.toString())
                }
                if (perPage != null) {
                  this.url.encodedParameters.append("per_page", perPage.toString())
                }
                if (state != null) {
                  this.url.encodedParameters.append("state", state.value.encodeURLParameter())
                }
              }
              return when (response.status.value) {
                200 -> PackageType.PackageNamePath.Versions.Get.Response.Ok(response.body())
                401 -> PackageType.PackageNamePath.Versions.Get.Response.Unauthorized(response.body())
                403 -> PackageType.PackageNamePath.Versions.Get.Response.Forbidden(response.body())
                404 -> PackageType.PackageNamePath.Versions.Get.Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }
          }

          public class PackageVersionIdPath internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
            private val _packageVersionId: Long,
          ) {
            public val delete: Delete = Delete(__client, _packageName, _packageVersionId)

            public val `get`: Get = Get(__client, _packageName, _packageVersionId)

            public val restore: Restore = Restore(__client, _packageName, _packageVersionId)

            public class Delete internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public suspend operator fun invoke(): PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response {
                val response = __client.delete("user/packages/docker/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                return when (response.status.value) {
                  204 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.NoContent
                  401 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.Unauthorized(response.body())
                  403 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.Forbidden(response.body())
                  404 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.NotFound(response.body())
                  else -> throw ResponseException(response, "")
                }
              }
            }

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public suspend operator fun invoke(): PackageVersion {
                val response = __client.get("user/packages/docker/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Restore internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public val post: Post = Post(__client, _packageName, _packageVersionId)

              public class Post internal constructor(
                private val __client: HttpClient,
                private val _packageName: String,
                private val _packageVersionId: Long,
              ) {
                public suspend operator fun invoke(): PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response {
                  val response = __client.post("user/packages/docker/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}/restore") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  }
                  return when (response.status.value) {
                    204 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.NoContent
                    401 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.Unauthorized(response.body())
                    403 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.Forbidden(response.body())
                    404 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.NotFound(response.body())
                    else -> throw ResponseException(response, "")
                  }
                }
              }
            }
          }
        }
      }
    }

    public class Nuget internal constructor(
      private val __client: HttpClient,
    ) {
      public fun packageName(packageName: String): PackageNamePath = PackageNamePath(__client, packageName)

      public class PackageNamePath internal constructor(
        private val __client: HttpClient,
        private val _packageName: String,
      ) {
        public val delete: Delete = Delete(__client, _packageName)

        public val `get`: Get = Get(__client, _packageName)

        public val restore: Restore = Restore(__client, _packageName)

        public val versions: Versions = Versions(__client, _packageName)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public suspend operator fun invoke(): PackageType.PackageNamePath.Delete.Response {
            val response = __client.delete("user/packages/nuget/${checkedPathSegment(this._packageName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              204 -> PackageType.PackageNamePath.Delete.Response.NoContent
              401 -> PackageType.PackageNamePath.Delete.Response.Unauthorized(response.body())
              403 -> PackageType.PackageNamePath.Delete.Response.Forbidden(response.body())
              404 -> PackageType.PackageNamePath.Delete.Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public suspend operator fun invoke(): Package {
            val response = __client.get("user/packages/nuget/${checkedPathSegment(this._packageName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Restore internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public val post: Post = Post(__client, _packageName)

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
          ) {
            public suspend operator fun invoke(token: String? = null): PackageType.PackageNamePath.Restore.Post.Response {
              val response = __client.post("user/packages/nuget/${checkedPathSegment(this._packageName.encodeURLParameter())}/restore") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (token != null) {
                  this.url.encodedParameters.append("token", token.encodeURLParameter())
                }
              }
              return when (response.status.value) {
                204 -> PackageType.PackageNamePath.Restore.Post.Response.NoContent
                401 -> PackageType.PackageNamePath.Restore.Post.Response.Unauthorized(response.body())
                403 -> PackageType.PackageNamePath.Restore.Post.Response.Forbidden(response.body())
                404 -> PackageType.PackageNamePath.Restore.Post.Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }
          }
        }

        public class Versions internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public val `get`: Get = Get(__client, _packageName)

          public fun packageVersionId(packageVersionId: Long): PackageVersionIdPath = PackageVersionIdPath(__client, _packageName, packageVersionId)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
          ) {
            public suspend operator fun invoke(
              page: Long? = null,
              perPage: Long? = null,
              state: PackageType.PackageNamePath.Versions.Get.State? = null,
            ): PackageType.PackageNamePath.Versions.Get.Response {
              val response = __client.get("user/packages/nuget/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (page != null) {
                  this.url.encodedParameters.append("page", page.toString())
                }
                if (perPage != null) {
                  this.url.encodedParameters.append("per_page", perPage.toString())
                }
                if (state != null) {
                  this.url.encodedParameters.append("state", state.value.encodeURLParameter())
                }
              }
              return when (response.status.value) {
                200 -> PackageType.PackageNamePath.Versions.Get.Response.Ok(response.body())
                401 -> PackageType.PackageNamePath.Versions.Get.Response.Unauthorized(response.body())
                403 -> PackageType.PackageNamePath.Versions.Get.Response.Forbidden(response.body())
                404 -> PackageType.PackageNamePath.Versions.Get.Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }
          }

          public class PackageVersionIdPath internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
            private val _packageVersionId: Long,
          ) {
            public val delete: Delete = Delete(__client, _packageName, _packageVersionId)

            public val `get`: Get = Get(__client, _packageName, _packageVersionId)

            public val restore: Restore = Restore(__client, _packageName, _packageVersionId)

            public class Delete internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public suspend operator fun invoke(): PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response {
                val response = __client.delete("user/packages/nuget/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                return when (response.status.value) {
                  204 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.NoContent
                  401 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.Unauthorized(response.body())
                  403 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.Forbidden(response.body())
                  404 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.NotFound(response.body())
                  else -> throw ResponseException(response, "")
                }
              }
            }

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public suspend operator fun invoke(): PackageVersion {
                val response = __client.get("user/packages/nuget/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Restore internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public val post: Post = Post(__client, _packageName, _packageVersionId)

              public class Post internal constructor(
                private val __client: HttpClient,
                private val _packageName: String,
                private val _packageVersionId: Long,
              ) {
                public suspend operator fun invoke(): PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response {
                  val response = __client.post("user/packages/nuget/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}/restore") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  }
                  return when (response.status.value) {
                    204 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.NoContent
                    401 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.Unauthorized(response.body())
                    403 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.Forbidden(response.body())
                    404 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.NotFound(response.body())
                    else -> throw ResponseException(response, "")
                  }
                }
              }
            }
          }
        }
      }
    }

    public class Container internal constructor(
      private val __client: HttpClient,
    ) {
      public fun packageName(packageName: String): PackageNamePath = PackageNamePath(__client, packageName)

      public class PackageNamePath internal constructor(
        private val __client: HttpClient,
        private val _packageName: String,
      ) {
        public val delete: Delete = Delete(__client, _packageName)

        public val `get`: Get = Get(__client, _packageName)

        public val restore: Restore = Restore(__client, _packageName)

        public val versions: Versions = Versions(__client, _packageName)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public suspend operator fun invoke(): PackageType.PackageNamePath.Delete.Response {
            val response = __client.delete("user/packages/container/${checkedPathSegment(this._packageName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              204 -> PackageType.PackageNamePath.Delete.Response.NoContent
              401 -> PackageType.PackageNamePath.Delete.Response.Unauthorized(response.body())
              403 -> PackageType.PackageNamePath.Delete.Response.Forbidden(response.body())
              404 -> PackageType.PackageNamePath.Delete.Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public suspend operator fun invoke(): Package {
            val response = __client.get("user/packages/container/${checkedPathSegment(this._packageName.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Restore internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public val post: Post = Post(__client, _packageName)

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
          ) {
            public suspend operator fun invoke(token: String? = null): PackageType.PackageNamePath.Restore.Post.Response {
              val response = __client.post("user/packages/container/${checkedPathSegment(this._packageName.encodeURLParameter())}/restore") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (token != null) {
                  this.url.encodedParameters.append("token", token.encodeURLParameter())
                }
              }
              return when (response.status.value) {
                204 -> PackageType.PackageNamePath.Restore.Post.Response.NoContent
                401 -> PackageType.PackageNamePath.Restore.Post.Response.Unauthorized(response.body())
                403 -> PackageType.PackageNamePath.Restore.Post.Response.Forbidden(response.body())
                404 -> PackageType.PackageNamePath.Restore.Post.Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }
          }
        }

        public class Versions internal constructor(
          private val __client: HttpClient,
          private val _packageName: String,
        ) {
          public val `get`: Get = Get(__client, _packageName)

          public fun packageVersionId(packageVersionId: Long): PackageVersionIdPath = PackageVersionIdPath(__client, _packageName, packageVersionId)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
          ) {
            public suspend operator fun invoke(
              page: Long? = null,
              perPage: Long? = null,
              state: PackageType.PackageNamePath.Versions.Get.State? = null,
            ): PackageType.PackageNamePath.Versions.Get.Response {
              val response = __client.get("user/packages/container/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (page != null) {
                  this.url.encodedParameters.append("page", page.toString())
                }
                if (perPage != null) {
                  this.url.encodedParameters.append("per_page", perPage.toString())
                }
                if (state != null) {
                  this.url.encodedParameters.append("state", state.value.encodeURLParameter())
                }
              }
              return when (response.status.value) {
                200 -> PackageType.PackageNamePath.Versions.Get.Response.Ok(response.body())
                401 -> PackageType.PackageNamePath.Versions.Get.Response.Unauthorized(response.body())
                403 -> PackageType.PackageNamePath.Versions.Get.Response.Forbidden(response.body())
                404 -> PackageType.PackageNamePath.Versions.Get.Response.NotFound(response.body())
                else -> throw ResponseException(response, "")
              }
            }
          }

          public class PackageVersionIdPath internal constructor(
            private val __client: HttpClient,
            private val _packageName: String,
            private val _packageVersionId: Long,
          ) {
            public val delete: Delete = Delete(__client, _packageName, _packageVersionId)

            public val `get`: Get = Get(__client, _packageName, _packageVersionId)

            public val restore: Restore = Restore(__client, _packageName, _packageVersionId)

            public class Delete internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public suspend operator fun invoke(): PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response {
                val response = __client.delete("user/packages/container/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                return when (response.status.value) {
                  204 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.NoContent
                  401 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.Unauthorized(response.body())
                  403 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.Forbidden(response.body())
                  404 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Delete.Response.NotFound(response.body())
                  else -> throw ResponseException(response, "")
                }
              }
            }

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public suspend operator fun invoke(): PackageVersion {
                val response = __client.get("user/packages/container/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Restore internal constructor(
              private val __client: HttpClient,
              private val _packageName: String,
              private val _packageVersionId: Long,
            ) {
              public val post: Post = Post(__client, _packageName, _packageVersionId)

              public class Post internal constructor(
                private val __client: HttpClient,
                private val _packageName: String,
                private val _packageVersionId: Long,
              ) {
                public suspend operator fun invoke(): PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response {
                  val response = __client.post("user/packages/container/${checkedPathSegment(this._packageName.encodeURLParameter())}/versions/${this._packageVersionId}/restore") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  }
                  return when (response.status.value) {
                    204 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.NoContent
                    401 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.Unauthorized(response.body())
                    403 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.Forbidden(response.body())
                    404 -> PackageType.PackageNamePath.Versions.PackageVersionIdPath.Restore.Post.Response.NotFound(response.body())
                    else -> throw ResponseException(response, "")
                  }
                }
              }
            }
          }
        }
      }
    }

    public object PackageType {
      public object PackageNamePath {
        public object Delete {
          public sealed interface Response {
            public data object NoContent : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response
          }
        }

        public object Restore {
          public object Post {
            public sealed interface Response {
              public data object NoContent : Response

              public data class Unauthorized(
                public val `value`: BasicError,
              ) : Response

              public data class Forbidden(
                public val `value`: BasicError,
              ) : Response

              public data class NotFound(
                public val `value`: BasicError,
              ) : Response
            }
          }
        }

        public object Versions {
          public object Get {
            @Serializable
            public enum class State(
              public val `value`: String,
            ) {
              @SerialName("active")
              Active("active"),
              @SerialName("deleted")
              Deleted("deleted"),
              ;
            }

            public sealed interface Response {
              public data class Ok(
                public val `value`: List<PackageVersion>,
              ) : Response

              public data class Unauthorized(
                public val `value`: BasicError,
              ) : Response

              public data class Forbidden(
                public val `value`: BasicError,
              ) : Response

              public data class NotFound(
                public val `value`: BasicError,
              ) : Response
            }
          }

          public object PackageVersionIdPath {
            public object Delete {
              public sealed interface Response {
                public data object NoContent : Response

                public data class Unauthorized(
                  public val `value`: BasicError,
                ) : Response

                public data class Forbidden(
                  public val `value`: BasicError,
                ) : Response

                public data class NotFound(
                  public val `value`: BasicError,
                ) : Response
              }
            }

            public object Restore {
              public object Post {
                public sealed interface Response {
                  public data object NoContent : Response

                  public data class Unauthorized(
                    public val `value`: BasicError,
                  ) : Response

                  public data class Forbidden(
                    public val `value`: BasicError,
                  ) : Response

                  public data class NotFound(
                    public val `value`: BasicError,
                  ) : Response
                }
              }
            }
          }
        }
      }
    }
  }

  public class PublicEmails internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/public_emails") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<io.github.model.Email>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }
  }

  public class Repos internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        visibility: Visibility? = null,
        affiliation: String? = null,
        type: Type? = null,
        sort: Sort? = null,
        direction: Direction? = null,
        perPage: Long? = null,
        page: Long? = null,
        since: Instant? = null,
        before: Instant? = null,
      ): Response {
        val response = __client.get("user/repos") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (visibility != null) {
            this.url.encodedParameters.append("visibility", visibility.value.encodeURLParameter())
          }
          if (affiliation != null) {
            this.url.encodedParameters.append("affiliation", affiliation.encodeURLParameter())
          }
          if (type != null) {
            this.url.encodedParameters.append("type", type.value.encodeURLParameter())
          }
          if (sort != null) {
            this.url.encodedParameters.append("sort", sort.value.encodeURLParameter())
          }
          if (direction != null) {
            this.url.encodedParameters.append("direction", direction.value.encodeURLParameter())
          }
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
          if (since != null) {
            this.url.encodedParameters.append("since", since.toString().encodeURLParameter())
          }
          if (before != null) {
            this.url.encodedParameters.append("before", before.toString().encodeURLParameter())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      @Serializable
      public enum class Visibility(
        public val `value`: String,
      ) {
        @SerialName("all")
        All("all"),
        @SerialName("public")
        Public("public"),
        @SerialName("private")
        Private("private"),
        ;
      }

      @Serializable
      public enum class Type(
        public val `value`: String,
      ) {
        @SerialName("all")
        All("all"),
        @SerialName("owner")
        Owner("owner"),
        @SerialName("public")
        Public("public"),
        @SerialName("private")
        Private("private"),
        @SerialName("member")
        Member("member"),
        ;
      }

      @Serializable
      public enum class Sort(
        public val `value`: String,
      ) {
        @SerialName("created")
        Created("created"),
        @SerialName("updated")
        Updated("updated"),
        @SerialName("pushed")
        Pushed("pushed"),
        @SerialName("full_name")
        FullName("full_name"),
        ;
      }

      @Serializable
      public enum class Direction(
        public val `value`: String,
      ) {
        @SerialName("asc")
        Asc("asc"),
        @SerialName("desc")
        Desc("desc"),
        ;
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<Repository>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class UnprocessableEntity(
          public val `value`: ValidationError,
        ) : Response
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        name: String,
        description: String? = null,
        homepage: String? = null,
        `private`: Boolean? = null,
        hasIssues: Boolean? = null,
        hasProjects: Boolean? = null,
        hasWiki: Boolean? = null,
        hasDiscussions: Boolean? = null,
        teamId: Long? = null,
        autoInit: Boolean? = null,
        gitignoreTemplate: String? = null,
        licenseTemplate: String? = null,
        allowSquashMerge: Boolean? = null,
        allowMergeCommit: Boolean? = null,
        allowRebaseMerge: Boolean? = null,
        allowAutoMerge: Boolean? = null,
        deleteBranchOnMerge: Boolean? = null,
        squashMergeCommitTitle: SquashMergeCommitTitle? = null,
        squashMergeCommitMessage: SquashMergeCommitMessage? = null,
        mergeCommitTitle: MergeCommitTitle? = null,
        mergeCommitMessage: MergeCommitMessage? = null,
        hasDownloads: Boolean? = null,
        isTemplate: Boolean? = null,
      ): Response {
        val response = __client.post("user/repos") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          `header`(HttpHeaders.Accept, ContentType("application", "scim+json").withParameter("q", "0.9"))
          contentType(ContentType.Application.Json)
          setBody(Body(name = name, description = description, homepage = homepage, private = private, hasIssues = hasIssues, hasProjects = hasProjects, hasWiki = hasWiki, hasDiscussions = hasDiscussions, teamId = teamId, autoInit = autoInit, gitignoreTemplate = gitignoreTemplate, licenseTemplate = licenseTemplate, allowSquashMerge = allowSquashMerge, allowMergeCommit = allowMergeCommit, allowRebaseMerge = allowRebaseMerge, allowAutoMerge = allowAutoMerge, deleteBranchOnMerge = deleteBranchOnMerge, squashMergeCommitTitle = squashMergeCommitTitle, squashMergeCommitMessage = squashMergeCommitMessage, mergeCommitTitle = mergeCommitTitle, mergeCommitMessage = mergeCommitMessage, hasDownloads = hasDownloads, isTemplate = isTemplate))
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body())
          304 -> Response.NotModified
          400 -> run {
            val ct = response.contentType()
            when {
              ct?.match(ContentType.Application.Json) == true -> Response.JsonBadRequest(response.body())
              ct?.match(ContentType("application", "scim+json")) == true -> Response.ScimJsonBadRequest(response.body())
              else -> Response.JsonBadRequest(response.body())
            }
          }
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      @Serializable
      public enum class SquashMergeCommitTitle(
        public val `value`: String,
      ) {
        @SerialName("PR_TITLE")
        PRTITLE("PR_TITLE"),
        @SerialName("COMMIT_OR_PR_TITLE")
        COMMITORPRTITLE("COMMIT_OR_PR_TITLE"),
        ;
      }

      @Serializable
      public enum class SquashMergeCommitMessage(
        public val `value`: String,
      ) {
        @SerialName("PR_BODY")
        PRBODY("PR_BODY"),
        @SerialName("COMMIT_MESSAGES")
        COMMITMESSAGES("COMMIT_MESSAGES"),
        BLANK("BLANK"),
        ;
      }

      @Serializable
      public enum class MergeCommitTitle(
        public val `value`: String,
      ) {
        @SerialName("PR_TITLE")
        PRTITLE("PR_TITLE"),
        @SerialName("MERGE_MESSAGE")
        MERGEMESSAGE("MERGE_MESSAGE"),
        ;
      }

      @Serializable
      public enum class MergeCommitMessage(
        public val `value`: String,
      ) {
        @SerialName("PR_BODY")
        PRBODY("PR_BODY"),
        @SerialName("PR_TITLE")
        PRTITLE("PR_TITLE"),
        BLANK("BLANK"),
        ;
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      internal data class Body(
        public val name: String,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val description: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val homepage: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val `private`: Boolean? = null,
        @SerialName("has_issues")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val hasIssues: Boolean? = null,
        @SerialName("has_projects")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val hasProjects: Boolean? = null,
        @SerialName("has_wiki")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val hasWiki: Boolean? = null,
        @SerialName("has_discussions")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val hasDiscussions: Boolean? = null,
        @SerialName("team_id")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val teamId: Long? = null,
        @SerialName("auto_init")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val autoInit: Boolean? = null,
        @SerialName("gitignore_template")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val gitignoreTemplate: String? = null,
        @SerialName("license_template")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val licenseTemplate: String? = null,
        @SerialName("allow_squash_merge")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val allowSquashMerge: Boolean? = null,
        @SerialName("allow_merge_commit")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val allowMergeCommit: Boolean? = null,
        @SerialName("allow_rebase_merge")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val allowRebaseMerge: Boolean? = null,
        @SerialName("allow_auto_merge")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val allowAutoMerge: Boolean? = null,
        @SerialName("delete_branch_on_merge")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val deleteBranchOnMerge: Boolean? = null,
        @SerialName("squash_merge_commit_title")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val squashMergeCommitTitle: SquashMergeCommitTitle? = null,
        @SerialName("squash_merge_commit_message")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val squashMergeCommitMessage: SquashMergeCommitMessage? = null,
        @SerialName("merge_commit_title")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val mergeCommitTitle: MergeCommitTitle? = null,
        @SerialName("merge_commit_message")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val mergeCommitMessage: MergeCommitMessage? = null,
        @SerialName("has_downloads")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val hasDownloads: Boolean? = null,
        @SerialName("is_template")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val isTemplate: Boolean? = null,
      )

      public sealed interface Response {
        public data class Created(
          public val `value`: FullRepository,
        ) : Response

        public data object NotModified : Response

        public data class JsonBadRequest(
          public val `value`: BasicError,
        ) : Response

        public data class ScimJsonBadRequest(
          public val `value`: ScimError,
        ) : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response

        public data class UnprocessableEntity(
          public val `value`: ValidationError,
        ) : Response
      }
    }
  }

  public class RepositoryInvitations internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public fun invitationId(invitationId: Long): InvitationIdPath = InvitationIdPath(__client, invitationId)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/repository_invitations") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<RepositoryInvitation>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }

    public class InvitationIdPath internal constructor(
      private val __client: HttpClient,
      private val _invitationId: Long,
    ) {
      public val delete: Delete = Delete(__client, _invitationId)

      public val patch: Patch = Patch(__client, _invitationId)

      public class Delete internal constructor(
        private val __client: HttpClient,
        private val _invitationId: Long,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.delete("user/repository_invitations/${this._invitationId}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            204 -> Response.NoContent
            304 -> Response.NotModified
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            409 -> Response.Conflict(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data object NoContent : Response

          public data object NotModified : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response

          public data class Conflict(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Patch internal constructor(
        private val __client: HttpClient,
        private val _invitationId: Long,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.patch("user/repository_invitations/${this._invitationId}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            204 -> Response.NoContent
            304 -> Response.NotModified
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            409 -> Response.Conflict(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data object NoContent : Response

          public data object NotModified : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response

          public data class Conflict(
            public val `value`: BasicError,
          ) : Response
        }
      }
    }
  }

  public class SocialAccounts internal constructor(
    private val __client: HttpClient,
  ) {
    public val delete: Delete = Delete(__client)

    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Delete internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(accountUrls: List<String>): Response {
        val response = __client.delete("user/social_accounts") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(Body(accountUrls = accountUrls))
        }
        return when (response.status.value) {
          204 -> Response.NoContent
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      @Serializable
      internal data class Body(
        @SerialName("account_urls")
        public val accountUrls: List<String>,
      )

      public sealed interface Response {
        public data object NoContent : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response

        public data class UnprocessableEntity(
          public val `value`: ValidationError,
        ) : Response
      }
    }

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/social_accounts") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<SocialAccount>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(accountUrls: List<String>): Response {
        val response = __client.post("user/social_accounts") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(Body(accountUrls = accountUrls))
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      @Serializable
      internal data class Body(
        @SerialName("account_urls")
        public val accountUrls: List<String>,
      )

      public sealed interface Response {
        public data class Created(
          public val `value`: List<SocialAccount>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response

        public data class UnprocessableEntity(
          public val `value`: ValidationError,
        ) : Response
      }
    }
  }

  public class SshSigningKeys internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public fun sshSigningKeyId(sshSigningKeyId: Long): SshSigningKeyIdPath = SshSigningKeyIdPath(__client, sshSigningKeyId)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/ssh_signing_keys") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<SshSigningKey>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(title: String? = null, key: String): Response {
        val response = __client.post("user/ssh_signing_keys") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(Body(title = title, key = key))
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      internal data class Body(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val title: String? = null,
        public val key: String,
      )

      public sealed interface Response {
        public data class Created(
          public val `value`: SshSigningKey,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response

        public data class UnprocessableEntity(
          public val `value`: ValidationError,
        ) : Response
      }
    }

    public class SshSigningKeyIdPath internal constructor(
      private val __client: HttpClient,
      private val _sshSigningKeyId: Long,
    ) {
      public val delete: Delete = Delete(__client, _sshSigningKeyId)

      public val `get`: Get = Get(__client, _sshSigningKeyId)

      public class Delete internal constructor(
        private val __client: HttpClient,
        private val _sshSigningKeyId: Long,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.delete("user/ssh_signing_keys/${this._sshSigningKeyId}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            204 -> Response.NoContent
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data object NoContent : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response
        }
      }

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _sshSigningKeyId: Long,
      ) {
        public suspend operator fun invoke(): Response {
          val response = __client.get("user/ssh_signing_keys/${this._sshSigningKeyId}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          return when (response.status.value) {
            200 -> Response.Ok(response.body())
            304 -> Response.NotModified
            401 -> Response.Unauthorized(response.body())
            403 -> Response.Forbidden(response.body())
            404 -> Response.NotFound(response.body())
            else -> throw ResponseException(response, "")
          }
        }

        public sealed interface Response {
          public data class Ok(
            public val `value`: SshSigningKey,
          ) : Response

          public data object NotModified : Response

          public data class Unauthorized(
            public val `value`: BasicError,
          ) : Response

          public data class Forbidden(
            public val `value`: BasicError,
          ) : Response

          public data class NotFound(
            public val `value`: BasicError,
          ) : Response
        }
      }
    }
  }

  public class Starred internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public fun owner(owner: String): OwnerPath = OwnerPath(__client, owner)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun json(
        sort: Sort? = null,
        direction: Direction? = null,
        perPage: Long? = null,
        page: Long? = null,
      ): JsonResponse {
        val response = __client.get("user/starred") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (sort != null) {
            this.url.encodedParameters.append("sort", sort.value.encodeURLParameter())
          }
          if (direction != null) {
            this.url.encodedParameters.append("direction", direction.value.encodeURLParameter())
          }
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> JsonResponse.Ok(response.body())
          304 -> NotModified
          401 -> Unauthorized(response.body())
          403 -> Forbidden(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public suspend fun vndGithubV3StarJson(
        sort: Sort? = null,
        direction: Direction? = null,
        perPage: Long? = null,
        page: Long? = null,
      ): VndGithubV3StarJsonResponse {
        val response = __client.get("user/starred") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType("application", "vnd.github.v3.star+json"))
          `header`(HttpHeaders.Accept, ContentType.Application.Json.withParameter("q", "0.9"))
          if (sort != null) {
            this.url.encodedParameters.append("sort", sort.value.encodeURLParameter())
          }
          if (direction != null) {
            this.url.encodedParameters.append("direction", direction.value.encodeURLParameter())
          }
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> VndGithubV3StarJsonResponse.Ok(response.body())
          304 -> NotModified
          401 -> Unauthorized(response.body())
          403 -> Forbidden(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      @Serializable
      public enum class Sort(
        public val `value`: String,
      ) {
        @SerialName("created")
        Created("created"),
        @SerialName("updated")
        Updated("updated"),
        ;
      }

      @Serializable
      public enum class Direction(
        public val `value`: String,
      ) {
        @SerialName("asc")
        Asc("asc"),
        @SerialName("desc")
        Desc("desc"),
        ;
      }

      public sealed interface JsonResponse {
        public data class Ok(
          public val `value`: List<Repository>,
        ) : JsonResponse
      }

      public sealed interface VndGithubV3StarJsonResponse {
        public data class Ok(
          public val `value`: List<StarredRepository>,
        ) : VndGithubV3StarJsonResponse
      }

      public data object NotModified : JsonResponse, VndGithubV3StarJsonResponse

      public data class Unauthorized(
        public val `value`: BasicError,
      ) : JsonResponse,
          VndGithubV3StarJsonResponse

      public data class Forbidden(
        public val `value`: BasicError,
      ) : JsonResponse,
          VndGithubV3StarJsonResponse
    }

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
        public val delete: Delete = Delete(__client, _owner, _repo)

        public val `get`: Get = Get(__client, _owner, _repo)

        public val put: Put = Put(__client, _owner, _repo)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _owner: String,
          private val _repo: String,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.delete("user/starred/${checkedPathSegment(this._owner.encodeURLParameter())}/${checkedPathSegment(this._repo.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              204 -> Response.NoContent
              304 -> Response.NotModified
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              404 -> Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            public data object NoContent : Response

            public data object NotModified : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _owner: String,
          private val _repo: String,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.get("user/starred/${checkedPathSegment(this._owner.encodeURLParameter())}/${checkedPathSegment(this._repo.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              204 -> Response.NoContent
              304 -> Response.NotModified
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              404 -> Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            public data object NoContent : Response

            public data object NotModified : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response
          }
        }

        public class Put internal constructor(
          private val __client: HttpClient,
          private val _owner: String,
          private val _repo: String,
        ) {
          public suspend operator fun invoke(): Response {
            val response = __client.put("user/starred/${checkedPathSegment(this._owner.encodeURLParameter())}/${checkedPathSegment(this._repo.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            return when (response.status.value) {
              204 -> Response.NoContent
              304 -> Response.NotModified
              401 -> Response.Unauthorized(response.body())
              403 -> Response.Forbidden(response.body())
              404 -> Response.NotFound(response.body())
              else -> throw ResponseException(response, "")
            }
          }

          public sealed interface Response {
            public data object NoContent : Response

            public data object NotModified : Response

            public data class Unauthorized(
              public val `value`: BasicError,
            ) : Response

            public data class Forbidden(
              public val `value`: BasicError,
            ) : Response

            public data class NotFound(
              public val `value`: BasicError,
            ) : Response
          }
        }
      }
    }
  }

  public class Subscriptions internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/subscriptions") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          401 -> Response.Unauthorized(response.body())
          403 -> Response.Forbidden(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<MinimalRepository>,
        ) : Response

        public data object NotModified : Response

        public data class Unauthorized(
          public val `value`: BasicError,
        ) : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response
      }
    }
  }

  public class Teams internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(perPage: Long? = null, page: Long? = null): Response {
        val response = __client.get("user/teams") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (perPage != null) {
            this.url.encodedParameters.append("per_page", perPage.toString())
          }
          if (page != null) {
            this.url.encodedParameters.append("page", page.toString())
          }
        }
        return when (response.status.value) {
          200 -> Response.Ok(response.body())
          304 -> Response.NotModified
          403 -> Response.Forbidden(response.body())
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        public data class Ok(
          public val `value`: List<TeamFull>,
        ) : Response

        public data object NotModified : Response

        public data class Forbidden(
          public val `value`: BasicError,
        ) : Response

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }
  }

  public class AccountIdPath internal constructor(
    private val __client: HttpClient,
    private val _accountId: Long,
  ) {
    public val `get`: Get = Get(__client, _accountId)

    public class Get internal constructor(
      private val __client: HttpClient,
      private val _accountId: Long,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("user/${this._accountId}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        return when (response.status.value) {
          200 -> response.body<Response.Ok>()
          404 -> Response.NotFound(response.body())
          else -> throw ResponseException(response, "")
        }
      }

      public sealed interface Response {
        @OptIn(ExperimentalSerializationApi::class)
        @JsonClassDiscriminator("user_view_type")
        @Serializable
        public sealed interface Ok : Response {
          /**
           * Private User
           */
          @SerialName("private")
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class Private(
            public val login: String,
            public val id: Long,
            @SerialName("node_id")
            public val nodeId: String,
            @SerialName("avatar_url")
            public val avatarUrl: String,
            @SerialName("gravatar_id")
            public val gravatarId: String?,
            public val url: String,
            @SerialName("html_url")
            public val htmlUrl: String,
            @SerialName("followers_url")
            public val followersUrl: String,
            @SerialName("following_url")
            public val followingUrl: String,
            @SerialName("gists_url")
            public val gistsUrl: String,
            @SerialName("starred_url")
            public val starredUrl: String,
            @SerialName("subscriptions_url")
            public val subscriptionsUrl: String,
            @SerialName("organizations_url")
            public val organizationsUrl: String,
            @SerialName("repos_url")
            public val reposUrl: String,
            @SerialName("events_url")
            public val eventsUrl: String,
            @SerialName("received_events_url")
            public val receivedEventsUrl: String,
            public val type: String,
            @SerialName("site_admin")
            public val siteAdmin: Boolean,
            public val name: String?,
            public val company: String?,
            public val blog: String?,
            public val location: String?,
            public val email: String?,
            @SerialName("notification_email")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val notificationEmail: Optional<String> = Optional.Absent,
            public val hireable: Boolean?,
            public val bio: String?,
            @SerialName("twitter_username")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val twitterUsername: Optional<String> = Optional.Absent,
            @SerialName("public_repos")
            public val publicRepos: Long,
            @SerialName("public_gists")
            public val publicGists: Long,
            public val followers: Long,
            public val following: Long,
            @SerialName("created_at")
            public val createdAt: Instant,
            @SerialName("updated_at")
            public val updatedAt: Instant,
            @SerialName("private_gists")
            public val privateGists: Long,
            @SerialName("total_private_repos")
            public val totalPrivateRepos: Long,
            @SerialName("owned_private_repos")
            public val ownedPrivateRepos: Long,
            @SerialName("disk_usage")
            public val diskUsage: Long,
            public val collaborators: Long,
            @SerialName("two_factor_authentication")
            public val twoFactorAuthentication: Boolean,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val plan: Plan? = null,
            @SerialName("business_plus")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val businessPlus: Boolean? = null,
            @SerialName("ldap_dn")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val ldapDn: String? = null,
          ) : Ok {
            @Serializable
            public data class Plan(
              public val collaborators: Long,
              public val name: String,
              public val space: Long,
              @SerialName("private_repos")
              public val privateRepos: Long,
            )
          }

          /**
           * Public User
           */
          @SerialName("public")
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class Public(
            public val login: String,
            public val id: Long,
            @SerialName("node_id")
            public val nodeId: String,
            @SerialName("avatar_url")
            public val avatarUrl: String,
            @SerialName("gravatar_id")
            public val gravatarId: String?,
            public val url: String,
            @SerialName("html_url")
            public val htmlUrl: String,
            @SerialName("followers_url")
            public val followersUrl: String,
            @SerialName("following_url")
            public val followingUrl: String,
            @SerialName("gists_url")
            public val gistsUrl: String,
            @SerialName("starred_url")
            public val starredUrl: String,
            @SerialName("subscriptions_url")
            public val subscriptionsUrl: String,
            @SerialName("organizations_url")
            public val organizationsUrl: String,
            @SerialName("repos_url")
            public val reposUrl: String,
            @SerialName("events_url")
            public val eventsUrl: String,
            @SerialName("received_events_url")
            public val receivedEventsUrl: String,
            public val type: String,
            @SerialName("site_admin")
            public val siteAdmin: Boolean,
            public val name: String?,
            public val company: String?,
            public val blog: String?,
            public val location: String?,
            public val email: String?,
            @SerialName("notification_email")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val notificationEmail: Optional<String> = Optional.Absent,
            public val hireable: Boolean?,
            public val bio: String?,
            @SerialName("twitter_username")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val twitterUsername: Optional<String> = Optional.Absent,
            @SerialName("public_repos")
            public val publicRepos: Long,
            @SerialName("public_gists")
            public val publicGists: Long,
            public val followers: Long,
            public val following: Long,
            @SerialName("created_at")
            public val createdAt: Instant,
            @SerialName("updated_at")
            public val updatedAt: Instant,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val plan: Plan? = null,
            @SerialName("private_gists")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val privateGists: Long? = null,
            @SerialName("total_private_repos")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val totalPrivateRepos: Long? = null,
            @SerialName("owned_private_repos")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val ownedPrivateRepos: Long? = null,
            @SerialName("disk_usage")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val diskUsage: Long? = null,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val collaborators: Long? = null,
          ) : Ok {
            @Serializable
            public data class Plan(
              public val collaborators: Long,
              public val name: String,
              public val space: Long,
              @SerialName("private_repos")
              public val privateRepos: Long,
            )
          }
        }

        public data class NotFound(
          public val `value`: BasicError,
        ) : Response
      }
    }
  }

  public class UserIdPath internal constructor(
    private val __client: HttpClient,
    private val _userId: String,
  ) {
    public val projectsV2: ProjectsV2 = ProjectsV2(__client, _userId)

    public class ProjectsV2 internal constructor(
      private val __client: HttpClient,
      private val _userId: String,
    ) {
      public fun projectNumber(projectNumber: Long): ProjectNumberPath = ProjectNumberPath(__client, _userId, projectNumber)

      public class ProjectNumberPath internal constructor(
        private val __client: HttpClient,
        private val _userId: String,
        private val _projectNumber: Long,
      ) {
        public val drafts: Drafts = Drafts(__client, _userId, _projectNumber)

        public class Drafts internal constructor(
          private val __client: HttpClient,
          private val _userId: String,
          private val _projectNumber: Long,
        ) {
          public val post: Post = Post(__client, _userId, _projectNumber)

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _userId: String,
            private val _projectNumber: Long,
          ) {
            public suspend operator fun invoke(title: String, body: String? = null): Response {
              val response = __client.post("user/${checkedPathSegment(this._userId.encodeURLParameter())}/projectsV2/${this._projectNumber}/drafts") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                contentType(ContentType.Application.Json)
                setBody(Body(title = title, body = body))
              }
              return when (response.status.value) {
                201 -> Response.Created(response.body())
                304 -> Response.NotModified
                401 -> Response.Unauthorized(response.body())
                403 -> Response.Forbidden(response.body())
                else -> throw ResponseException(response, "")
              }
            }

            @OptIn(ExperimentalSerializationApi::class)
            @Serializable
            internal data class Body(
              public val title: String,
              @EncodeDefault(EncodeDefault.Mode.NEVER)
              public val body: String? = null,
            )

            public sealed interface Response {
              public data class Created(
                public val `value`: ProjectsV2ItemSimple,
              ) : Response

              public data object NotModified : Response

              public data class Unauthorized(
                public val `value`: BasicError,
              ) : Response

              public data class Forbidden(
                public val `value`: BasicError,
              ) : Response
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

internal fun admitsUser_Codespaces_Post_One(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["repository_id"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["ref"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["location"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["geo"], json, exact) { property -> admitsUser_Codespaces_Post_One_Geo(property, json, exact) }
  && admitsOptional(value["client_ip"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["machine"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["devcontainer_path"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["multi_repo_permissions_opt_out"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["working_directory"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["idle_timeout_minutes"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["display_name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["retention_period_minutes"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "repository_id", "ref", "location", "geo", "client_ip", "machine", "devcontainer_path", "multi_repo_permissions_opt_out", "working_directory", "idle_timeout_minutes", "display_name", "retention_period_minutes" -> true; else -> false } }

internal fun admitsUser_Codespaces_Post_One_Geo(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, User.Codespaces.Post.One.Geo.serializer().descriptor)

internal fun admitsUser_Codespaces_Post_Two(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["pull_request"]) { property -> admitsUser_Codespaces_Post_Two_PullRequest(property, json, exact) }
  && admitsOptional(value["location"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["geo"], json, exact) { property -> admitsUser_Codespaces_Post_One_Geo(property, json, exact) }
  && admitsOptional(value["machine"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["devcontainer_path"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["working_directory"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["idle_timeout_minutes"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "pull_request", "location", "geo", "machine", "devcontainer_path", "working_directory", "idle_timeout_minutes" -> true; else -> false } }

internal fun admitsUser_Codespaces_Post_Two_PullRequest(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["pull_request_number"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["repository_id"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "pull_request_number", "repository_id" -> true; else -> false } }
