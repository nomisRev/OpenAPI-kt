package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.time.Instant
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * A repository on GitHub.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Repository(
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  public val name: String,
  @SerialName("full_name")
  public val fullName: String,
  public val license: NullableLicenseSimple?,
  public val forks: Long,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val permissions: Permissions? = null,
  public val owner: SimpleUser,
  @Required
  public val `private`: Boolean = false,
  @SerialName("html_url")
  public val htmlUrl: String,
  public val description: String?,
  public val fork: Boolean,
  public val url: String,
  @SerialName("archive_url")
  public val archiveUrl: String,
  @SerialName("assignees_url")
  public val assigneesUrl: String,
  @SerialName("blobs_url")
  public val blobsUrl: String,
  @SerialName("branches_url")
  public val branchesUrl: String,
  @SerialName("collaborators_url")
  public val collaboratorsUrl: String,
  @SerialName("comments_url")
  public val commentsUrl: String,
  @SerialName("commits_url")
  public val commitsUrl: String,
  @SerialName("compare_url")
  public val compareUrl: String,
  @SerialName("contents_url")
  public val contentsUrl: String,
  @SerialName("contributors_url")
  public val contributorsUrl: String,
  @SerialName("deployments_url")
  public val deploymentsUrl: String,
  @SerialName("downloads_url")
  public val downloadsUrl: String,
  @SerialName("events_url")
  public val eventsUrl: String,
  @SerialName("forks_url")
  public val forksUrl: String,
  @SerialName("git_commits_url")
  public val gitCommitsUrl: String,
  @SerialName("git_refs_url")
  public val gitRefsUrl: String,
  @SerialName("git_tags_url")
  public val gitTagsUrl: String,
  @SerialName("git_url")
  public val gitUrl: String,
  @SerialName("issue_comment_url")
  public val issueCommentUrl: String,
  @SerialName("issue_events_url")
  public val issueEventsUrl: String,
  @SerialName("issues_url")
  public val issuesUrl: String,
  @SerialName("keys_url")
  public val keysUrl: String,
  @SerialName("labels_url")
  public val labelsUrl: String,
  @SerialName("languages_url")
  public val languagesUrl: String,
  @SerialName("merges_url")
  public val mergesUrl: String,
  @SerialName("milestones_url")
  public val milestonesUrl: String,
  @SerialName("notifications_url")
  public val notificationsUrl: String,
  @SerialName("pulls_url")
  public val pullsUrl: String,
  @SerialName("releases_url")
  public val releasesUrl: String,
  @SerialName("ssh_url")
  public val sshUrl: String,
  @SerialName("stargazers_url")
  public val stargazersUrl: String,
  @SerialName("statuses_url")
  public val statusesUrl: String,
  @SerialName("subscribers_url")
  public val subscribersUrl: String,
  @SerialName("subscription_url")
  public val subscriptionUrl: String,
  @SerialName("tags_url")
  public val tagsUrl: String,
  @SerialName("teams_url")
  public val teamsUrl: String,
  @SerialName("trees_url")
  public val treesUrl: String,
  @SerialName("clone_url")
  public val cloneUrl: String,
  @SerialName("mirror_url")
  public val mirrorUrl: String?,
  @SerialName("hooks_url")
  public val hooksUrl: String,
  @SerialName("svn_url")
  public val svnUrl: String,
  public val homepage: String?,
  public val language: String?,
  @SerialName("forks_count")
  public val forksCount: Long,
  @SerialName("stargazers_count")
  public val stargazersCount: Long,
  @SerialName("watchers_count")
  public val watchersCount: Long,
  public val size: Long,
  @SerialName("default_branch")
  public val defaultBranch: String,
  @SerialName("open_issues_count")
  public val openIssuesCount: Long,
  @SerialName("is_template")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val isTemplate: Boolean? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val topics: List<String>? = null,
  @SerialName("has_issues")
  @Required
  public val hasIssues: Boolean = true,
  @SerialName("has_projects")
  @Required
  public val hasProjects: Boolean = true,
  @SerialName("has_wiki")
  @Required
  public val hasWiki: Boolean = true,
  @SerialName("has_pages")
  public val hasPages: Boolean,
  @SerialName("has_downloads")
  @Required
  public val hasDownloads: Boolean = true,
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
  @Required
  public val archived: Boolean = false,
  public val disabled: Boolean,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val visibility: String? = null,
  @SerialName("pushed_at")
  public val pushedAt: Instant?,
  @SerialName("created_at")
  public val createdAt: Instant?,
  @SerialName("updated_at")
  public val updatedAt: Instant?,
  @SerialName("allow_rebase_merge")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val allowRebaseMerge: Boolean? = null,
  @SerialName("temp_clone_token")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val tempCloneToken: String? = null,
  @SerialName("allow_squash_merge")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val allowSquashMerge: Boolean? = null,
  @SerialName("allow_auto_merge")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val allowAutoMerge: Boolean? = null,
  @SerialName("delete_branch_on_merge")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val deleteBranchOnMerge: Boolean? = null,
  @SerialName("allow_update_branch")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val allowUpdateBranch: Boolean? = null,
  @SerialName("use_squash_pr_title_as_default")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val useSquashPrTitleAsDefault: Boolean? = null,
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
  @SerialName("allow_merge_commit")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val allowMergeCommit: Boolean? = null,
  @SerialName("allow_forking")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val allowForking: Boolean? = null,
  @SerialName("web_commit_signoff_required")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val webCommitSignoffRequired: Boolean? = null,
  @SerialName("open_issues")
  public val openIssues: Long,
  public val watchers: Long,
  @SerialName("master_branch")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val masterBranch: String? = null,
  @SerialName("starred_at")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val starredAt: String? = null,
  @SerialName("anonymous_access_enabled")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val anonymousAccessEnabled: Boolean? = null,
  @SerialName("code_search_index_status")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val codeSearchIndexStatus: CodeSearchIndexStatus? = null,
) {
  /**
   * The status of the code search index for this repository
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class CodeSearchIndexStatus(
    @SerialName("lexical_search_ok")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val lexicalSearchOk: Boolean? = null,
    @SerialName("lexical_commit_sha")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val lexicalCommitSha: String? = null,
  )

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

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Permissions(
    public val admin: Boolean,
    public val pull: Boolean,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val triage: Boolean? = null,
    public val push: Boolean,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val maintain: Boolean? = null,
  )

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
  public enum class SquashMergeCommitTitle(
    public val `value`: String,
  ) {
    @SerialName("PR_TITLE")
    PRTITLE("PR_TITLE"),
    @SerialName("COMMIT_OR_PR_TITLE")
    COMMITORPRTITLE("COMMIT_OR_PR_TITLE"),
    ;
  }
}

internal fun admitsRepository(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["full_name"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["license"], json, exact) { property -> admitsNullableLicenseSimple(property, json, exact) }
  && admitsRequired(value["forks"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["permissions"]) { property -> admitsRepository_Permissions(property, json, exact) }
  && admitsRequired(value["owner"]) { property -> admitsSimpleUser(property, json, exact) }
  && admitsRequired(value["private"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["html_url"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["description"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["fork"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["archive_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["assignees_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["blobs_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["branches_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["collaborators_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["comments_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["commits_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["compare_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["contents_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["contributors_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["deployments_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["downloads_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["events_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["forks_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["git_commits_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["git_refs_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["git_tags_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["git_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["issue_comment_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["issue_events_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["issues_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["keys_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["labels_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["languages_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["merges_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["milestones_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["notifications_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["pulls_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["releases_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["ssh_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["stargazers_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["statuses_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["subscribers_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["subscription_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["tags_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["teams_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["trees_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["clone_url"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["mirror_url"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["hooks_url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["svn_url"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["homepage"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["language"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["forks_count"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["stargazers_count"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["watchers_count"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["size"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["default_branch"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["open_issues_count"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["is_template"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["topics"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsRequired(value["has_issues"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["has_projects"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["has_wiki"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["has_pages"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["has_downloads"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["has_discussions"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["has_pull_requests"]) { property -> admitsBoolean(property, exact) }
  && admitsOptionalEnum(value["pull_request_creation_policy"], json, exact) { property -> admitsRepository_PullRequestCreationPolicy(property, json, exact) }
  && admitsOptional(value["has_commit_comments"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["archived"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["disabled"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["visibility"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["pushed_at"], json, exact) { property -> admitsInstant(property, json, exact) }
  && admitsNullable(value["created_at"], json, exact) { property -> admitsInstant(property, json, exact) }
  && admitsNullable(value["updated_at"], json, exact) { property -> admitsInstant(property, json, exact) }
  && admitsOptional(value["allow_rebase_merge"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["temp_clone_token"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["allow_squash_merge"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["allow_auto_merge"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["delete_branch_on_merge"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["allow_update_branch"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["use_squash_pr_title_as_default"]) { property -> admitsBoolean(property, exact) }
  && admitsOptionalEnum(value["squash_merge_commit_title"], json, exact) { property -> admitsRepository_SquashMergeCommitTitle(property, json, exact) }
  && admitsOptionalEnum(value["squash_merge_commit_message"], json, exact) { property -> admitsRepository_SquashMergeCommitMessage(property, json, exact) }
  && admitsOptionalEnum(value["merge_commit_title"], json, exact) { property -> admitsRepository_MergeCommitTitle(property, json, exact) }
  && admitsOptionalEnum(value["merge_commit_message"], json, exact) { property -> admitsRepository_MergeCommitMessage(property, json, exact) }
  && admitsOptional(value["allow_merge_commit"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["allow_forking"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["web_commit_signoff_required"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["open_issues"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["watchers"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["master_branch"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["starred_at"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["anonymous_access_enabled"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["code_search_index_status"]) { property -> admitsRepository_CodeSearchIndexStatus(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "name", "full_name", "license", "forks", "permissions", "owner", "private", "html_url", "description", "fork", "url", "archive_url", "assignees_url", "blobs_url", "branches_url", "collaborators_url", "comments_url", "commits_url", "compare_url", "contents_url", "contributors_url", "deployments_url", "downloads_url", "events_url", "forks_url", "git_commits_url", "git_refs_url", "git_tags_url", "git_url", "issue_comment_url", "issue_events_url", "issues_url", "keys_url", "labels_url", "languages_url", "merges_url", "milestones_url", "notifications_url", "pulls_url", "releases_url", "ssh_url", "stargazers_url", "statuses_url", "subscribers_url", "subscription_url", "tags_url", "teams_url", "trees_url", "clone_url", "mirror_url", "hooks_url", "svn_url", "homepage", "language", "forks_count", "stargazers_count", "watchers_count", "size", "default_branch", "open_issues_count", "is_template", "topics", "has_issues", "has_projects", "has_wiki", "has_pages", "has_downloads", "has_discussions", "has_pull_requests", "pull_request_creation_policy", "has_commit_comments", "archived", "disabled", "visibility", "pushed_at", "created_at", "updated_at", "allow_rebase_merge", "temp_clone_token", "allow_squash_merge", "allow_auto_merge", "delete_branch_on_merge", "allow_update_branch", "use_squash_pr_title_as_default", "squash_merge_commit_title", "squash_merge_commit_message", "merge_commit_title", "merge_commit_message", "allow_merge_commit", "allow_forking", "web_commit_signoff_required", "open_issues", "watchers", "master_branch", "starred_at", "anonymous_access_enabled", "code_search_index_status" -> true; else -> false } }

internal fun admitsRepository_CodeSearchIndexStatus(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["lexical_search_ok"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["lexical_commit_sha"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "lexical_search_ok", "lexical_commit_sha" -> true; else -> false } }

internal fun admitsRepository_MergeCommitMessage(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Repository.MergeCommitMessage.serializer().descriptor)

internal fun admitsRepository_MergeCommitTitle(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Repository.MergeCommitTitle.serializer().descriptor)

internal fun admitsRepository_Permissions(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["admin"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["pull"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["triage"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["push"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["maintain"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "admin", "pull", "triage", "push", "maintain" -> true; else -> false } }

internal fun admitsRepository_PullRequestCreationPolicy(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Repository.PullRequestCreationPolicy.serializer().descriptor)

internal fun admitsRepository_SquashMergeCommitMessage(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Repository.SquashMergeCommitMessage.serializer().descriptor)

internal fun admitsRepository_SquashMergeCommitTitle(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Repository.SquashMergeCommitTitle.serializer().descriptor)
