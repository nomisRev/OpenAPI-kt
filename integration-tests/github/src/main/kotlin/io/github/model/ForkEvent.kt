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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class ForkEvent(
  public val action: String,
  public val forkee: Forkee,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Forkee(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val id: Long? = null,
    @SerialName("node_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val nodeId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val name: String? = null,
    @SerialName("full_name")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val fullName: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val `private`: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val owner: SimpleUser? = null,
    @SerialName("html_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val htmlUrl: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val description: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val fork: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val url: String? = null,
    @SerialName("forks_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val forksUrl: String? = null,
    @SerialName("keys_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val keysUrl: String? = null,
    @SerialName("collaborators_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val collaboratorsUrl: String? = null,
    @SerialName("teams_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val teamsUrl: String? = null,
    @SerialName("hooks_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val hooksUrl: String? = null,
    @SerialName("issue_events_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val issueEventsUrl: String? = null,
    @SerialName("events_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val eventsUrl: String? = null,
    @SerialName("assignees_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val assigneesUrl: String? = null,
    @SerialName("branches_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val branchesUrl: String? = null,
    @SerialName("tags_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val tagsUrl: String? = null,
    @SerialName("blobs_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val blobsUrl: String? = null,
    @SerialName("git_tags_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val gitTagsUrl: String? = null,
    @SerialName("git_refs_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val gitRefsUrl: String? = null,
    @SerialName("trees_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val treesUrl: String? = null,
    @SerialName("statuses_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val statusesUrl: String? = null,
    @SerialName("languages_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val languagesUrl: String? = null,
    @SerialName("stargazers_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val stargazersUrl: String? = null,
    @SerialName("contributors_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val contributorsUrl: String? = null,
    @SerialName("subscribers_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val subscribersUrl: String? = null,
    @SerialName("subscription_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val subscriptionUrl: String? = null,
    @SerialName("commits_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val commitsUrl: String? = null,
    @SerialName("git_commits_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val gitCommitsUrl: String? = null,
    @SerialName("comments_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val commentsUrl: String? = null,
    @SerialName("issue_comment_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val issueCommentUrl: String? = null,
    @SerialName("contents_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val contentsUrl: String? = null,
    @SerialName("compare_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val compareUrl: String? = null,
    @SerialName("merges_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val mergesUrl: String? = null,
    @SerialName("archive_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val archiveUrl: String? = null,
    @SerialName("downloads_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val downloadsUrl: String? = null,
    @SerialName("issues_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val issuesUrl: String? = null,
    @SerialName("pulls_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val pullsUrl: String? = null,
    @SerialName("milestones_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val milestonesUrl: String? = null,
    @SerialName("notifications_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val notificationsUrl: String? = null,
    @SerialName("labels_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val labelsUrl: String? = null,
    @SerialName("releases_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val releasesUrl: String? = null,
    @SerialName("deployments_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val deploymentsUrl: String? = null,
    @SerialName("created_at")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val createdAt: Optional<Instant> = Optional.Absent,
    @SerialName("updated_at")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val updatedAt: Optional<Instant> = Optional.Absent,
    @SerialName("pushed_at")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val pushedAt: Optional<Instant> = Optional.Absent,
    @SerialName("git_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val gitUrl: String? = null,
    @SerialName("ssh_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val sshUrl: String? = null,
    @SerialName("clone_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val cloneUrl: String? = null,
    @SerialName("svn_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val svnUrl: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val homepage: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val size: Long? = null,
    @SerialName("stargazers_count")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val stargazersCount: Long? = null,
    @SerialName("watchers_count")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val watchersCount: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val language: Optional<String> = Optional.Absent,
    @SerialName("has_issues")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val hasIssues: Boolean? = null,
    @SerialName("has_projects")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val hasProjects: Boolean? = null,
    @SerialName("has_downloads")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val hasDownloads: Boolean? = null,
    @SerialName("has_wiki")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val hasWiki: Boolean? = null,
    @SerialName("has_pages")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val hasPages: Boolean? = null,
    @SerialName("has_discussions")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val hasDiscussions: Boolean? = null,
    @SerialName("has_pull_requests")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val hasPullRequests: Boolean? = null,
    @SerialName("pull_request_creation_policy")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val pullRequestCreationPolicy: PullRequestCreationPolicy? = null,
    @SerialName("has_commit_comments")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val hasCommitComments: Boolean? = null,
    @SerialName("forks_count")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val forksCount: Long? = null,
    @SerialName("mirror_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val mirrorUrl: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val archived: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val disabled: Boolean? = null,
    @SerialName("open_issues_count")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val openIssuesCount: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val license: Optional<NullableLicenseSimple> = Optional.Absent,
    @SerialName("allow_forking")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val allowForking: Boolean? = null,
    @SerialName("is_template")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val isTemplate: Boolean? = null,
    @SerialName("web_commit_signoff_required")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val webCommitSignoffRequired: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val topics: List<String>? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val visibility: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val forks: Long? = null,
    @SerialName("open_issues")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val openIssues: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val watchers: Long? = null,
    @SerialName("default_branch")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val defaultBranch: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val `public`: Boolean? = null,
  ) {
    @Serializable
    public enum class PullRequestCreationPolicy(
      public val `value`: String,
    ) {
      @SerialName("all")
      All("all"),
      @SerialName("collaborators_only")
      CollaboratorsOnly("collaborators_only"),
      ;
    }
  }
}

internal fun admitsForkEvent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["action"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["forkee"]) { property -> admitsForkEvent_Forkee(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "action", "forkee" -> true; else -> false } }

internal fun admitsForkEvent_Forkee(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["id"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["full_name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["private"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["owner"]) { property -> admitsSimpleUser(property, json, exact) }
  && admitsOptional(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["fork"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["forks_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["keys_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["collaborators_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["teams_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["hooks_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["issue_events_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["events_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["assignees_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["branches_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["tags_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["blobs_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["git_tags_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["git_refs_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["trees_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["statuses_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["languages_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["stargazers_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["contributors_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["subscribers_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["subscription_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["commits_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["git_commits_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["comments_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["issue_comment_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["contents_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["compare_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["merges_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["archive_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["downloads_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["issues_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["pulls_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["milestones_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["notifications_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["labels_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["releases_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["deployments_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["created_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsOptional(value["updated_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsOptional(value["pushed_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsOptional(value["git_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["ssh_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["clone_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["svn_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["homepage"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["size"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["stargazers_count"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["watchers_count"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["language"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["has_issues"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["has_projects"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["has_downloads"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["has_wiki"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["has_pages"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["has_discussions"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["has_pull_requests"]) { property -> admitsBoolean(property, exact) }
  && admitsOptionalEnum(value["pull_request_creation_policy"], json, exact) { property -> admitsForkEvent_Forkee_PullRequestCreationPolicy(property, json, exact) }
  && admitsOptional(value["has_commit_comments"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["forks_count"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["mirror_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["archived"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["disabled"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["open_issues_count"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["license"]) { property -> admitsNullableLicenseSimple(property, json, exact) }
  && admitsOptional(value["allow_forking"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["is_template"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["web_commit_signoff_required"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["topics"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["visibility"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["forks"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["open_issues"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["watchers"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["default_branch"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["public"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "name", "full_name", "private", "owner", "html_url", "description", "fork", "url", "forks_url", "keys_url", "collaborators_url", "teams_url", "hooks_url", "issue_events_url", "events_url", "assignees_url", "branches_url", "tags_url", "blobs_url", "git_tags_url", "git_refs_url", "trees_url", "statuses_url", "languages_url", "stargazers_url", "contributors_url", "subscribers_url", "subscription_url", "commits_url", "git_commits_url", "comments_url", "issue_comment_url", "contents_url", "compare_url", "merges_url", "archive_url", "downloads_url", "issues_url", "pulls_url", "milestones_url", "notifications_url", "labels_url", "releases_url", "deployments_url", "created_at", "updated_at", "pushed_at", "git_url", "ssh_url", "clone_url", "svn_url", "homepage", "size", "stargazers_count", "watchers_count", "language", "has_issues", "has_projects", "has_downloads", "has_wiki", "has_pages", "has_discussions", "has_pull_requests", "pull_request_creation_policy", "has_commit_comments", "forks_count", "mirror_url", "archived", "disabled", "open_issues_count", "license", "allow_forking", "is_template", "web_commit_signoff_required", "topics", "visibility", "forks", "open_issues", "watchers", "default_branch", "public" -> true; else -> false } }

internal fun admitsForkEvent_Forkee_PullRequestCreationPolicy(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ForkEvent.Forkee.PullRequestCreationPolicy.serializer().descriptor)
