package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class IssueCommentEvent(
  public val action: String,
  public val issue: Issue,
  public val comment: IssueComment,
)

internal fun admitsIssueCommentEvent(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["action"]) { property -> admitsString(property, json) }
  && admitsRequired(value["issue"]) { property -> admitsIssue(property, json) }
  && admitsRequired(value["comment"]) { property -> admitsIssueComment(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "action", "issue", "comment" -> true; else -> false } }
