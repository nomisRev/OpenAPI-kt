package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class InteractionGroup(
  public val `value`: String,
) {
  @SerialName("existing_users")
  ExistingUsers("existing_users"),
  @SerialName("contributors_only")
  ContributorsOnly("contributors_only"),
  @SerialName("collaborators_only")
  CollaboratorsOnly("collaborators_only"),
  ;
}

internal fun admitsInteractionGroup(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, InteractionGroup.serializer().descriptor)
