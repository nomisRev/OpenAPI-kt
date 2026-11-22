package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class AuthorAssociation(
  public val `value`: String,
) {
  COLLABORATOR("COLLABORATOR"),
  CONTRIBUTOR("CONTRIBUTOR"),
  @SerialName("FIRST_TIMER")
  FIRSTTIMER("FIRST_TIMER"),
  @SerialName("FIRST_TIME_CONTRIBUTOR")
  FIRSTTIMECONTRIBUTOR("FIRST_TIME_CONTRIBUTOR"),
  MANNEQUIN("MANNEQUIN"),
  MEMBER("MEMBER"),
  NONE("NONE"),
  OWNER("OWNER"),
  ;
}

internal fun admitsAuthorAssociation(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, AuthorAssociation.serializer().descriptor)
