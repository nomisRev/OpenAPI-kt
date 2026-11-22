package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class PullRequestMinimal(
  public val id: Long,
  public val number: Long,
  public val url: String,
  public val head: Head,
  public val base: Base,
) {
  @Serializable
  public data class Base(
    public val ref: String,
    public val sha: String,
    public val repo: Repo,
  ) {
    @Serializable
    public data class Repo(
      public val id: Long,
      public val url: String,
      public val name: String,
    )
  }

  @Serializable
  public data class Head(
    public val ref: String,
    public val sha: String,
    public val repo: Repo,
  ) {
    @Serializable
    public data class Repo(
      public val id: Long,
      public val url: String,
      public val name: String,
    )
  }
}

internal fun admitsPullRequestMinimal(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["number"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["head"]) { property -> admitsPullRequestMinimal_Head(property, json, exact) }
  && admitsRequired(value["base"]) { property -> admitsPullRequestMinimal_Base(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "number", "url", "head", "base" -> true; else -> false } }

internal fun admitsPullRequestMinimal_Base(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["ref"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["sha"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["repo"]) { property -> admitsPullRequestMinimal_Base_Repo(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "ref", "sha", "repo" -> true; else -> false } }

internal fun admitsPullRequestMinimal_Base_Repo(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "url", "name" -> true; else -> false } }

internal fun admitsPullRequestMinimal_Head(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["ref"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["sha"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["repo"]) { property -> admitsPullRequestMinimal_Head_Repo(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "ref", "sha", "repo" -> true; else -> false } }

internal fun admitsPullRequestMinimal_Head_Repo(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "url", "name" -> true; else -> false } }
